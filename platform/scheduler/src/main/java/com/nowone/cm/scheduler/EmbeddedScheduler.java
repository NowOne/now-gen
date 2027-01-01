package com.nowone.cm.scheduler;

import com.nowone.cm.service.JobScheduler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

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

    private record Registered(Definition definition, BiConsumer<String, Map<String, Integer>> callback) {}

    private record Active(Schedule schedule, ScheduledTask task) {}

    private final Map<String, Registered> registered = new LinkedHashMap<>();
    private final Map<String, Active> active = new HashMap<>();
    private ScheduledTaskRegistrar registrar;
    private final Settings settings;
    private final Map<String, Job> jobs = new HashMap<>();

    public EmbeddedScheduler(Settings settings) {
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
        if (settings.company() == null) return false;
        if (registrar != null
                || jobs.containsKey(definition.name())
                || registered.putIfAbsent(
                                definition.name(), new Registered(definition, Objects.requireNonNull(callback)))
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
        install(name, schedule, true);
    }

    private void install(String name, Schedule schedule, boolean persist) {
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
        Runnable callback = () -> execute(job, schedule);
        ScheduledTask next = Objects.requireNonNull(
                job.definition().retry().maxRetries() == 0
                        ? registrar.scheduleFixedDelayTask(new FixedDelayTask(callback, delay, delay))
                        : registrar.scheduleTriggerTask(new RetryTrigger(
                                        callback, delay, job.definition().retry())
                                .task()));
        try {
            if (persist) save(file(name), schedule);
        } catch (RuntimeException failure) {
            next.cancel(false);
            throw failure;
        }
        active.put(name, new Active(schedule, next));
        if (previous != null) previous.task().cancel(false);
    }

    private void execute(Registered job, Schedule schedule) {
        Definition definition = job.definition();
        if (!current(definition.name(), schedule)) return;
        JobClaims.run(settings.company(), definition.name(), schedule.arguments(), definition.concurrency(), () -> {
            // 대기 중 교체되거나 종료된 회차는 실행하지 않는다. 업무 호출은 관리 잠금 밖에서 한다.
            if (current(definition.name(), schedule)) job.callback().accept(settings.company(), schedule.arguments());
        });
    }

    private synchronized boolean current(String name, Schedule schedule) {
        Active current = active.get(name);
        return current != null && current.schedule() == schedule;
    }

    @Override
    public synchronized void destroy() {
        active.values().forEach(current -> current.task().cancel(false));
        active.clear();
    }

    private Path file(String name) {
        return settings.directory().resolve(settings.company()).resolve(name + ".properties");
    }

    private static Schedule read(Path file) {
        Properties values = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            values.load(input);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        long delay = Long.parseLong((String) values.remove("delayMillis"));
        Map<String, Integer> args = new HashMap<>();
        for (String key : values.stringPropertyNames()) {
            if (!key.startsWith("arg.")) throw new IllegalArgumentException("알 수 없는 예약 속성입니다.");
            args.put(key.substring(4), Integer.valueOf(values.getProperty(key)));
        }
        return new Schedule(delay, args);
    }

    private static void save(Path file, Schedule schedule) {
        Properties values = new Properties();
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
