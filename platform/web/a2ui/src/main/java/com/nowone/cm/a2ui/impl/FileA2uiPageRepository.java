package com.nowone.cm.a2ui.impl;

import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageException.Reason;
import com.nowone.cm.a2ui.A2uiPageRepository;
import com.nowone.cm.a2ui.A2uiPageService.Page;
import com.nowone.cm.a2ui.A2uiPageService.Status;
import com.nowone.cm.a2ui.A2uiPageValidator;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** 테스트 DB 초기화와 무관한 서버 저장소다. 디렉터리는 로그인한 회사에서만 결정한다. */
public final class FileA2uiPageRepository implements A2uiPageRepository {
    private static final Object[] LOCKS =
            IntStream.range(0, 64).mapToObj(_ -> new Object()).toArray();
    private static final System.Logger LOG = System.getLogger(FileA2uiPageRepository.class.getName());
    private static final Pattern SLUG = Pattern.compile("[a-z](?:[a-z0-9-]{0,62}[a-z0-9])?");
    private static final Pattern REVISION_FILE = Pattern.compile("[1-9][0-9]{0,17}[.]json");
    private final ObjectMapper objectMapper;
    private final Path root;

    private final boolean archiveVersions;

    public FileA2uiPageRepository(ObjectMapper objectMapper, Path root) {
        this(objectMapper, root, true);
    }

    FileA2uiPageRepository(ObjectMapper objectMapper, Path root, boolean archiveVersions) {
        this.archiveVersions = archiveVersions;
        this.objectMapper = objectMapper;
        this.root = root.toAbsolutePath().normalize();
    }

    private Path directory(String company) {
        if (company == null || company.isBlank()) throw new A2uiPageException(Reason.FORBIDDEN);
        return root.resolve(HexFormat.of().formatHex(company.getBytes(StandardCharsets.UTF_8)));
    }

    private Path file(String company, String slug) {
        if (slug == null || !SLUG.matcher(slug).matches()) throw new A2uiPageException(Reason.INVALID);
        return directory(company).resolve("page-" + slug + ".json");
    }

    @Override
    public Page read(String company, String slug) throws IOException {
        Page page = readFile(file(company, slug), slug);
        if (page.live() == null || page.liveRevision() != null) return page;
        try {
            return recoverPublication(page, historyDirectory(company, slug));
        } catch (A2uiPageException | JacksonException | IOException error) {
            // 현재본은 이미 검증했다. 이력 자체를 조회하거나 복원할 때는 오류를 그대로 전달한다.
            LOG.log(
                    System.Logger.Level.WARNING,
                    "구형 게시 버전 추론 중단: {0} ({1})",
                    slug,
                    error.getClass().getSimpleName());
            return page;
        }
    }

    private Page recoverPublication(Page page, Path history) throws IOException {
        String slug = page.slug();
        // 구형 초안에만 필요한 경로다. 보관된 직전 게시본과 내용이 일치할 때만 버전을 복구한다.
        for (long revision = page.revision() - 1; revision > 0; revision--) {
            Path path = history.resolve(revision + ".json");
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) break;
            Page previous = readFile(path, slug);
            if (previous.revision() != revision || !previous.source().equals(page.source())) break;
            if (previous.status() == Status.DRAFT) continue;
            if (previous.status() == Status.PUBLISHED && previous.spec().equals(page.live())) {
                return new Page(
                        slug, page.source(), page.revision(), page.spec(), page.status(), page.live(), revision);
            }
            break;
        }
        return page;
    }

    private static boolean validPublication(Page page) {
        Long revision = page.liveRevision();
        if (page.live() == null) return revision == null;
        return page.status() == Status.DRAFT
                && A2uiPageValidator.hasTitle(page.live())
                && (revision == null || (revision > 0 && revision < page.revision()));
    }

    private Page readFile(Path path, String slug) throws IOException {
        byte[] data;
        try {
            if (!Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)
                    .isRegularFile()) throw new A2uiPageException(Reason.NOT_FOUND);
            data = Files.readAllBytes(path);
        } catch (NoSuchFileException missing) {
            throw new A2uiPageException(Reason.NOT_FOUND, missing);
        }
        Page page = objectMapper.readValue(data, Page.class);
        if (page == null
                || !slug.equals(page.slug())
                || page.source() == null
                || page.source().isBlank()
                || page.revision() < 1
                || !A2uiPageValidator.hasTitle(page.spec())
                || !validPublication(page)) throw new InvalidObjectException("저장한 페이지 메타데이터 불일치");
        return page;
    }

    @Override
    public List<Page> list(String company) throws IOException {
        Path directory = directory(company);
        if (!Files.isDirectory(directory)) return List.of();
        List<Page> pages = new ArrayList<>();
        try (Stream<Path> paths = Files.list(directory)) {
            for (String name :
                    paths.map(path -> path.getFileName().toString()).sorted().toList()) {
                if (name.startsWith("page-") && name.endsWith(".json")) {
                    try {
                        pages.add(read(company, name.substring(5, name.length() - 5)));
                    } catch (A2uiPageException error) {
                        LOG.log(System.Logger.Level.WARNING, "페이지 목록에서 경로 제외: {0} ({1})", name, error.reason());
                    } catch (JacksonException | InvalidObjectException error) {
                        // 파싱 예외의 메시지에는 원본 JSON이 들어갈 수 있다.
                        LOG.log(
                                System.Logger.Level.WARNING,
                                "페이지 파일 내용 오류: {0} ({1})",
                                name,
                                error.getClass().getSimpleName());
                    } catch (IOException error) {
                        LOG.log(System.Logger.Level.WARNING, "페이지 파일 읽기 실패: " + name, error);
                    }
                }
            }
        }
        return pages;
    }

    @Override
    public Page update(String company, String slug, UnaryOperator<Page> change) throws IOException {
        Path target = file(company, slug);
        Path directory = Files.createDirectories(target.getParent());
        synchronized (LOCKS[Math.floorMod(directory.hashCode(), LOCKS.length)]) {
            return publish(company, slug, change, target, directory);
        }
    }

    private Page publish(String company, String slug, UnaryOperator<Page> change, Path target, Path directory)
            throws IOException {
        try (FileChannel channel = FileChannel.open(
                        directory.resolve(".publish.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                FileLock lock = channel.lock()) {
            Page previous = Files.exists(target, LinkOption.NOFOLLOW_LINKS) ? read(company, slug) : null;
            Page next = change.apply(previous);
            if (!A2uiPageValidator.hasTitle(next.spec()) || !validPublication(next))
                throw new A2uiPageException(Reason.INVALID);
            if (previous != null && !archiveVersions && previous == next) return previous;
            if (previous != null && archiveVersions) {
                Path archive =
                        Files.createDirectories(historyDirectory(company, slug)).resolve(previous.revision() + ".json");
                if (!Files.exists(archive)) write(archive, previous);
                else if (!readFile(archive, slug).equals(previous)) throw new IOException("이력 충돌");
            }
            write(target, next);
            return next;
        }
    }

    private void write(Path target, Page page) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), ".page-", ".tmp");
        try {
            Files.write(temp, objectMapper.writeValueAsBytes(page));
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private Path historyDirectory(String company, String slug) {
        return file(company, slug).getParent().resolve("history").resolve("page-" + slug);
    }

    @Override
    public List<Long> history(String company, String slug) throws IOException {
        // 이력 번호 조회에는 현재본 검증만 필요하므로 구형 초안의 이전 게시본을 복원하지 않는다.
        long current = readFile(file(company, slug), slug).revision();
        Path directory = historyDirectory(company, slug);
        if (!Files.isDirectory(directory)) return List.of(current);
        try (Stream<Path> paths = Files.list(directory)) {
            return Stream.concat(
                            Stream.of(current),
                            paths.map(path -> path.getFileName().toString())
                                    .filter(REVISION_FILE.asMatchPredicate())
                                    .map(name -> Long.parseLong(name, 0, name.length() - 5, 10))
                                    .filter(number -> number < current)
                                    .sorted(java.util.Comparator.reverseOrder()))
                    .toList();
        }
    }

    @Override
    public Page version(String company, String slug, long revision) throws IOException {
        return readFile(historyDirectory(company, slug).resolve(revision + ".json"), slug);
    }
}
