package com.nowone.cm.scheduler;

import com.nowone.cm.service.JobScheduler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.config.TriggerTask;

/** 내장 실행 한 곳에서 개발자가 등록한 작업만 선택한다. 외부 입력을 코드나 빈 이름으로 해석하지 않는다. */
@AutoConfiguration
@ConditionalOnProperty(name = "now.scheduler.enabled", havingValue = "true")
@EnableConfigurationProperties(EmbeddedScheduler.Settings.class)
@EnableScheduling
public class EmbeddedScheduler
        implements JobScheduler,
                JobScheduler.Managed,
                SchedulingConfigurer,
                org.springframework.beans.factory.DisposableBean {

    @ConfigurationProperties(prefix = "now.scheduler", ignoreUnknownFields = false)
    public record Settings(boolean enabled, String job, String company, Path directory) {
        public Settings {
            if ((company == null) != (directory == null)
                    || company != null
                            && (!company.matches("[a-zA-Z0-9_-]{1,80}")
                                    || directory.toString().isBlank()))
                throw new IllegalArgumentException("예약 회사와 저장 경로를 함께 지정하세요.");
            if (job == null ? company == null : !job.matches("[a-z][a-z0-9.-]{0,79}"))
                throw new IllegalArgumentException("등록한 작업 이름을 지정하세요.");
        }
    }

    private record Job(Runnable task, Duration delay) {}

    private record Registered(Definition definition, Resume resume, Predicate<Instant> selector, TimedJob callback) {}

    private record Active(Schedule schedule, ScheduledTask task, ResumeTrigger trigger) {
        void cancel() {
            if (task != null) task.cancel(false);
        }
    }

    private final Clock clock;

    private final Map<String, Registered> registered = new LinkedHashMap<>();
    private final Map<String, Active> active = new HashMap<>();
    private ScheduledTaskRegistrar registrar;
    private final Settings settings;
    private final Map<String, Job> jobs = new HashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public EmbeddedScheduler(Settings settings) {
        this(settings, Clock.systemUTC());
    }

    EmbeddedScheduler(Settings settings, Clock clock) {
        this.clock = clock;
        this.settings = settings;
    }

    @Override
    public void register(String name, Runnable task, Duration delay) {
        Objects.requireNonNull(task);
        addJob(name, () -> JobClaims.run(settings.company(), name, Map.of(), Concurrency.DEFAULT, task), delay);
    }

    @Override
    public void register(String name, List<String> companies, Consumer<String> task, Duration delay) {
        List<String> targets = List.copyOf(companies);
        Objects.requireNonNull(task);
        addJob(
                name,
                () -> targets.forEach(company ->
                        JobClaims.run(company, name, Map.of(), Concurrency.DEFAULT, () -> task.accept(company))),
                delay);
    }

    private void addJob(String name, Runnable task, Duration delay) {
        if (name == null || name.isBlank() || delay == null || delay.isNegative() || delay.isZero())
            throw new IllegalArgumentException("작업 이름과 실행 주기를 확인하세요.");
        if (registered.containsKey(name) || jobs.putIfAbsent(name, new Job(task, delay)) != null)
            throw new IllegalStateException("중복된 예약 작업입니다.");
    }

    @Override
    public boolean selects(String name) {
        return name.equals(settings.job());
    }

    @Override
    public synchronized boolean register(Definition definition, BiConsumer<String, Map<String, Integer>> callback) {
        Objects.requireNonNull(callback);
        return addManaged(definition, null, null, (company, args, target) -> callback.accept(company, args));
    }

    @Override
    public synchronized boolean register(
            Definition definition, Resume resume, Predicate<Instant> selector, TimedJob callback) {
        if (resume == null || (resume == Resume.CUSTOM) != (selector != null))
            throw new IllegalArgumentException("사용자 정의 재개 조건을 확인하세요.");
        return addManaged(definition, resume, selector, callback);
    }

    private boolean addManaged(Definition definition, Resume resume, Predicate<Instant> selector, TimedJob callback) {
        if (settings.company() == null) return false;
        if (registrar != null
                || jobs.containsKey(definition.name())
                || registered.putIfAbsent(
                                definition.name(),
                                new Registered(definition, resume, selector, Objects.requireNonNull(callback)))
                        != null) throw new IllegalStateException("작업 등록 시점 또는 중복 이름을 확인하세요.");
        return true;
    }

    @Override
    public synchronized void configureTasks(ScheduledTaskRegistrar registrar) {
        if (settings.job() != null) {
            Job selected = jobs.get(settings.job());
            if (selected == null) throw new IllegalArgumentException("등록되지 않은 예약 작업입니다.");
            registrar.addFixedDelayTask(selected.task(), selected.delay());
        }
        this.registrar = registrar;
        for (String name : registered.keySet()) {
            Path file = file(name);
            if (!Files.notExists(file)) install(name, read(file), false);
        }
    }

    private void requireCompany(String company) {
        if (company == null || !company.equals(settings.company())) throw new SecurityException("예약 관리 권한이 없습니다.");
    }

    @Override
    public synchronized List<Entry> list(String company) {
        requireCompany(company);
        return registered.values().stream()
                .map(job -> {
                    Active current = active.get(job.definition().name());
                    return new Entry(job.definition(), current == null ? null : current.schedule());
                })
                .toList();
    }

    @Override
    public synchronized void schedule(String company, String name, Schedule schedule) {
        requireCompany(company);
        install(name, new Saved(schedule, null), true);
    }

    private record Saved(Schedule schedule, ResumeTrigger.Cursor cursor) {}

    private void install(String name, Saved saved, boolean persist) {
        Schedule schedule = saved.schedule();
        Registered job = registered.get(name);
        if (job == null) throw new IllegalArgumentException("등록되지 않은 예약 작업입니다.");
        Map<String, Integer> limits = job.definition().limits();
        if (!limits.keySet().equals(schedule.arguments().keySet()))
            throw new IllegalArgumentException("허용되지 않은 인수입니다.");
        schedule.arguments().forEach((key, value) -> {
            if (value < 1 || value > limits.get(key)) throw new IllegalArgumentException("인수 범위를 확인하세요.");
        });
        Active previous = active.get(name);
        if (previous != null && previous.schedule().equals(schedule)) return;
        Duration delay = Duration.ofMillis(schedule.delayMillis());
        Runnable callback = () -> execute(job, schedule, null);
        ResumeTrigger trigger = job.resume() == null
                ? null
                : new ResumeTrigger(
                        job.resume(),
                        job.selector(),
                        schedule.delayMillis(),
                        job.definition().retry(),
                        saved.cursor(),
                        clock,
                        cursor -> save(file(name), schedule, cursor));
        ScheduledTask next;
        if (trigger != null) {
            next = trigger.paused() ? null : start(job, schedule, trigger);
        } else {
            next = Objects.requireNonNull(
                    job.definition().retry().maxRetries() == 0
                            ? registrar.scheduleFixedDelayTask(new FixedDelayTask(callback, delay, delay))
                            : registrar.scheduleTriggerTask(new RetryTrigger(
                                            callback, delay, job.definition().retry())
                                    .task()));
        }
        Active replacement = new Active(schedule, next, trigger);
        try {
            ResumeTrigger.Cursor cursor = trigger == null ? null : trigger.cursor();
            if (persist || !Objects.equals(cursor, saved.cursor())) save(file(name), schedule, cursor);
        } catch (RuntimeException failure) {
            replacement.cancel();
            throw failure;
        }
        active.put(name, replacement);
        if (previous != null) previous.cancel();
    }

    private ScheduledTask start(Registered job, Schedule schedule, ResumeTrigger trigger) {
        return Objects.requireNonNull(
                registrar.scheduleTriggerTask(new TriggerTask(() -> execute(job, schedule, trigger), trigger)));
    }

    @Override
    public synchronized void resume(String company, String name) {
        requireCompany(company);
        Active held = active.get(name);
        if (held == null || held.task() != null) throw new IllegalStateException("보류된 예약이 없습니다.");
        ScheduledTask next = start(registered.get(name), held.schedule(), held.trigger());
        active.put(name, new Active(held.schedule(), next, held.trigger()));
    }

    private void execute(Registered job, Schedule schedule, ResumeTrigger trigger) {
        Definition definition = job.definition();
        String name = definition.name();
        synchronized (this) {
            if (!current(name, schedule, trigger) || trigger != null && !trigger.ready()) return;
        }
        JobClaims.run(settings.company(), name, schedule.arguments(), definition.concurrency(), () -> {
            // 대기 중 교체되거나 종료된 회차는 실행하지 않는다. 업무 호출은 관리 잠금 밖에서 한다.
            Instant target;
            synchronized (this) {
                if (!current(name, schedule, trigger)) return;
                target = trigger == null ? clock.instant() : trigger.claim();
            }
            if (target == null) return;
            boolean success = false;
            try {
                job.callback().run(settings.company(), schedule.arguments(), target);
                success = true;
            } finally {
                synchronized (this) {
                    if (trigger != null && current(name, schedule, trigger)) trigger.finish(target, success);
                }
            }
        });
    }

    private boolean current(String name, Schedule schedule, ResumeTrigger trigger) {
        Active current = active.get(name);
        return current != null && current.schedule() == schedule && current.trigger() == trigger;
    }

    @Override
    public synchronized void destroy() {
        active.values().forEach(Active::cancel);
        active.clear();
    }

    private Path file(String name) {
        return settings.directory().resolve(settings.company()).resolve(name + ".properties");
    }

    private static Saved read(Path file) {
        Properties values = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            values.load(input);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        long delay = Long.parseLong((String) values.remove("delayMillis"));
        ResumeTrigger.Cursor cursor = ResumeTrigger.Cursor.read(values);
        Map<String, Integer> args = new HashMap<>();
        for (String key : values.stringPropertyNames()) {
            if (!key.startsWith("arg.")) throw new IllegalArgumentException("알 수 없는 예약 속성입니다.");
            args.put(key.substring(4), Integer.valueOf(values.getProperty(key)));
        }
        return new Saved(new Schedule(delay, args), cursor);
    }

    private static void save(Path file, Schedule schedule, ResumeTrigger.Cursor cursor) {
        Properties values = new Properties();
        if (cursor != null) cursor.write(values);
        values.setProperty("delayMillis", Long.toString(schedule.delayMillis()));
        schedule.arguments().forEach((key, value) -> values.setProperty("arg." + key, value.toString()));
        try {
            Files.createDirectories(file.getParent());
            Path pending = Files.createTempFile(file.getParent(), "schedule-", ".tmp");
            try {
                try (OutputStream output = Files.newOutputStream(pending)) {
                    values.store(output, null);
                }
                Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(pending);
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
