package com.nowone.cm.gen.dbml;

import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.data.info.FieldInfo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.lang.model.SourceVersion;

/** 저장소의 DBML 문법만 허용한다. 해석하지 못한 열은 누락시키지 않고 위치를 보고한다. */
public final class DbmlParser {
    private static final Pattern TABLE = Pattern.compile("(?i)table\\s+([a-z][a-z0-9_]*)\\s*\\{");
    private static final Pattern COLUMN =
            Pattern.compile("(?i)([a-z][a-z0-9_]*)\\s+([a-z]+)(?:\\((\\d+)\\))?\\s*(?:\\[(.*)])?");
    private static final Map<String, String> NAMES = Map.of(
            "now_cms_cnt",
            "CmsContent",
            "now_cms_cnt_rev",
            "CmsContentRevision",
            "now_cms_cnt_board",
            "CmsContentBoard",
            "now_cms_cnt_taxon",
            "CmsContentTaxon",
            "now_cms_cnt_media_ref",
            "CmsContentMediaRef",
            "now_cms_cnt_pub_evt",
            "CmsContentPubEvent");
    private static final Set<String> TREES = Set.of("now_hr_group", "now_cms_taxon", "now_cms_board");

    private static final String MESSAGE = "now_share_message";
    private final Path shareModel;

    /** 외부 DBML은 수동 관리 예외 없이 단일 키 규칙을 적용한다. */
    public DbmlParser() {
        shareModel = null;
    }

    /** 저장소가 관리하는 파일에만 복합 식별자 예외를 허용한다. */
    public DbmlParser(Path repositoryRoot) {
        shareModel = repositoryRoot.toAbsolutePath().normalize().resolve("database/dbml/share.dbml");
    }

    public record Schema(List<EntityInfo> tables, List<String> warnings, List<String> manualTables) {
        /** 수동 관리 테이블을 직접 선택하면 빈 결과나 일반 테이블로 처리하지 않는다. */
        public void rejectManualSelection(String table) {
            if (table != null && manualTables.contains(table)) {
                throw new IllegalArgumentException("수동 관리 테이블은 생성할 수 없습니다. " + table);
            }
        }
    }

    public Schema parse(Path file) throws IOException {
        List<EntityInfo> tables = new ArrayList<>();
        Set<String> names = new HashSet<>();
        List<String> warnings = new ArrayList<>();
        List<String> manualTables = new ArrayList<>();
        boolean registered = file.toAbsolutePath().normalize().equals(shareModel);
        boolean manual = false;
        boolean messageKey = false;
        List<FieldInfo> fields = new ArrayList<>();
        Set<String> members = new HashSet<>();
        String table = null;
        boolean indexes = false;
        String[] lines = stripLiterals(Files.readString(file).replaceFirst("^\uFEFF", ""), file)
                .split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty()) continue;
            String where = file.getFileName() + ":" + (i + 1) + " ";
            if (table == null) {
                if (line.matches("(?i)ref\\b.*")) {
                    warnings.add(where + "외래 키를 별도 반영하세요.");
                    continue;
                }
                Matcher match = TABLE.matcher(line);
                if (!match.matches()) throw new IllegalArgumentException(where + "Table 선언이 필요합니다. " + line);
                table = match.group(1);
                manual = registered && MESSAGE.equals(table);
                messageKey = false;
                if (!names.add(table)) throw new IllegalArgumentException(where + "중복 테이블 " + table);
                continue;
            }
            if (indexes) {
                if (line.equals("}")) indexes = false;
                else if (manual
                        && !messageKey
                        && line.replaceAll("\\s+", "").equalsIgnoreCase("(comp_oid,language_code,message_key)[pk]"))
                    messageKey = true;
                else if (line.matches("(?i).*\\b(pk|primary key)\\b.*"))
                    throw new IllegalArgumentException(where + "인덱스 PK 대신 한 컬럼에 [pk]를 선언하세요.");
                else if (line.contains("{")) throw new IllegalArgumentException(where + "잘못된 인덱스 블록");
                continue;
            }
            if (line.equals("}")) {
                if (manual) {
                    // 수동 구현도 열 선언과 식별자를 검사한다. 복합 키를 단일 키로 축소하지 않는다.
                    if (!messageKey
                            || fields.stream().anyMatch(FieldInfo::isKey)
                            || !members.containsAll(Set.of("compOid", "languageCode", "messageKey"))) {
                        throw new IllegalArgumentException(where + table + " 수동 관리 복합 PK를 확인하세요.");
                    }
                    manualTables.add(table);
                    warnings.add(where + table + " 수동 관리 복합 PK로 생성에서 제외합니다.");
                } else {
                    if (fields.stream().filter(FieldInfo::isKey).count() != 1)
                        throw new IllegalArgumentException(where + table + " 단일 PK가 필요합니다.");
                    String entity = NAMES.getOrDefault(table, camel(table.replaceFirst("^now_", ""), true));
                    tables.add(new EntityInfo(
                            entity,
                            table,
                            fields,
                            TREES.contains(table) ? EntityInfo.TREE_TYPE : EntityInfo.NORMAL_TYPE));
                }
                fields = new ArrayList<>();
                members.clear();
                table = null;
            } else if (line.matches("(?i)indexes\\s*\\{")) {
                indexes = true;
                warnings.add(where + table + " 인덱스를 별도 반영하세요.");
            } else if (!line.matches("(?i)note\\s*:.*")) {
                Matcher column = COLUMN.matcher(line);
                if (!column.matches()) throw new IllegalArgumentException(where + "지원하지 않는 컬럼 선언 " + line);
                FieldInfo field = field(column, where, warnings);
                if (!members.add(field.getFieldName()))
                    throw new IllegalArgumentException(where + "중복 필드 " + field.getFieldName());
                fields.add(field);
            }
        }
        if (table != null || tables.isEmpty())
            throw new IllegalArgumentException(file + " 비어 있거나 닫히지 않은 Table " + table);
        return new Schema(List.copyOf(tables), List.copyOf(warnings), List.copyOf(manualTables));
    }

    private static FieldInfo field(Matcher match, String where, List<String> warnings) {
        String column = match.group(1);
        String name = camel(column, false);
        if (!SourceVersion.isIdentifier(name) || SourceVersion.isKeyword(name))
            throw new IllegalArgumentException(where + "Java 필드명으로 사용할 수 없습니다. " + name);
        String type = match.group(2).toUpperCase(Locale.ROOT);
        Integer length = match.group(3) == null ? null : Integer.valueOf(match.group(3));
        if (length != null && length < 1) throw new IllegalArgumentException(where + "길이는 양수여야 합니다.");
        boolean required = false;
        boolean key = false;
        for (String raw :
                match.group(4) == null ? new String[0] : match.group(4).split(",")) {
            String option = raw.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            switch (option) {
                case "pk", "primary key" -> key = true;
                case "not null" -> required = true;
                case "null", "" -> {}
                default -> {
                    if (!option.matches("note\\s*:.*")) warnings.add(where + column + " 제약을 별도 반영하세요. " + option);
                }
            }
        }
        String javaType = switch (type) {
            case "CHAR", "VARCHAR", "TEXT", "CLOB" -> "String";
            case "INT", "INTEGER", "SMALLINT" -> "Integer";
            case "BIGINT" -> "Long";
            case "BOOLEAN", "BOOL" -> "Boolean";
            case "DOUBLE" -> "Double";
            case "FLOAT" -> "Float";
            case "BINARY", "VARBINARY", "BLOB" -> "byte[]";
            default -> throw new IllegalArgumentException(where + "지원하지 않는 타입 " + type);
        };
        boolean clob = type.equals("TEXT") || type.equals("CLOB") || type.equals("BLOB");
        if (name.equals("oid") && !javaType.equals("String"))
            throw new IllegalArgumentException(where + "공통 DTO의 oid는 문자열만 지원합니다.");
        return new DbmlColumn(name, column, javaType, key, required, length, clob, type);
    }

    private static String camel(String sql, boolean capital) {
        StringBuilder value = new StringBuilder();
        for (char c : sql.toCharArray()) {
            if (c == '_') {
                capital = true;
                continue;
            }
            value.append(capital ? Character.toUpperCase(c) : value.isEmpty() ? Character.toLowerCase(c) : c);
            capital = false;
        }
        if (value.isEmpty()) throw new IllegalArgumentException("빈 이름 " + sql);
        return value.toString();
    }

    // 주석과 노트 안의 괄호, 쉼표, URL과 가짜 컬럼을 무시하되 진단용 줄 번호는 보존한다.
    private static String stripLiterals(String text, Path file) {
        StringBuilder code = new StringBuilder();
        String end = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (end != null) {
                if (text.startsWith(end, i)) {
                    i += end.length() - 1;
                    if (end.equals("\n")) code.append('\n');
                    end = null;
                } else if (c == '\n') code.append(c);
                else if (c == '\\' && end.length() == 1 && !end.equals("\n")) i++;
            } else if (text.startsWith("//", i)) {
                end = "\n";
                i++;
            } else if (text.startsWith("/*", i)) {
                code.append(' ');
                end = "*/";
                i++;
            } else if (text.startsWith("'''", i)) {
                end = "'''";
                i += 2;
            } else if (c == '\'' || c == '"' || c == '`') {
                end = String.valueOf(c);
            } else code.append(c);
        }
        if (end != null && !end.equals("\n")) throw new IllegalArgumentException(file + " 닫히지 않은 주석 또는 문자열");
        return code.toString();
    }
}
