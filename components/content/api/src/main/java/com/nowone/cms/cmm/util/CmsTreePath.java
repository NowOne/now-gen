package com.nowone.cms.cmm.util;

/** 게시판과 분류 트리가 공유하는 경로 문법. 깊이와 저장 길이는 각 도메인의 상수로 제한한다. */
record CmsTreePath(String separator, int maxLength) {
    String root(String oid) {
        return oid == null || oid.isBlank() ? null : separator + oid.trim();
    }

    String child(String parentPath, String oid) {
        if (oid == null || oid.isBlank()) return null;
        String segment = oid.trim();
        if (parentPath == null || parentPath.isBlank()) return root(segment);

        String parent = parentPath.trim();
        int end = parent.length();
        while (end > 0 && parent.charAt(end - 1) == separator.charAt(0)) end--;
        return parent.substring(0, end) + separator + segment;
    }

    long depth(String fullPath) {
        if (fullPath == null) return 0;
        String path = fullPath.trim();
        long depth = 0;
        for (int i = 1; i < path.length(); i++) {
            if (path.charAt(i) == separator.charAt(0)) depth++;
        }
        return depth;
    }

    boolean valid(String fullPath) {
        if (fullPath == null) return false;
        String path = fullPath.trim();
        return path.length() <= maxLength
                && path.startsWith(separator)
                && !path.endsWith(separator)
                && !path.contains(separator + separator);
    }

    boolean descendant(String candidatePath, String ancestorPath) {
        if (candidatePath == null || ancestorPath == null) return false;
        String candidate = candidatePath.trim();
        String ancestor = ancestorPath.trim();
        return !ancestor.isEmpty()
                && candidate.length() > ancestor.length()
                && candidate.startsWith(ancestor)
                && candidate.charAt(ancestor.length()) == separator.charAt(0);
    }

    boolean self(String oid, String parentOid) {
        return oid != null && parentOid != null && oid.trim().equals(parentOid.trim());
    }
}
