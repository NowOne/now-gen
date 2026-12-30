package com.nowone.common.validator.impl;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 필요한 문자 개수와 최대 연속 반복 조건을 동시에 만족할 수 있는 문자 구성을 선택한다. */
final class PasswordCharacterPool {

    record Requirement(String characters, int count) {}

    private record Group(int mask, String characters) {
        boolean satisfies(int requirement) {
            return (mask & (1 << requirement)) != 0;
        }
    }

    private final List<Requirement> requirements;
    private final List<Group> groups;
    private final int length;
    private final int maximumOccurrences;

    private PasswordCharacterPool(String alphabet, List<Requirement> requirements, int length, int maximumRun) {
        this.requirements = requirements.stream()
                .filter(requirement -> requirement.count() > 0)
                .toList();
        this.length = length;
        // 한 문자의 모든 연속 구간 사이에 다른 문자가 있어야 하므로 개수에도 상한이 생긴다.
        this.maximumOccurrences = maximumRun * (length + 1) / (maximumRun + 1);
        this.groups = groupCharacters(alphabet);
    }

    static char[] generate(
            CryptoService cryptoService, String alphabet, List<Requirement> requirements, int length, int maximumRun) {
        return new PasswordCharacterPool(alphabet, requirements, length, maximumRun).generate(cryptoService);
    }

    /**
     * 같은 최소 개수 조건들을 동시에 만족하는 문자들을 동일 그룹으로 묶는다.
     * 문자 그룹은 서로 배타적이므로 반복 제약까지 포함한 그룹별 최대 사용량을 계산할 수 있다.
     */
    private List<Group> groupCharacters(String alphabet) {
        Set<Character> characters = new LinkedHashSet<>();
        alphabet.chars().forEach(character -> characters.add((char) character));
        for (Requirement requirement : requirements) {
            requirement.characters().chars().forEach(character -> characters.add((char) character));
        }

        Map<Integer, StringBuilder> byMask = new LinkedHashMap<>();
        for (char character : characters) {
            int mask = 0;
            for (int requirement = 0; requirement < requirements.size(); requirement++) {
                if (requirements.get(requirement).characters().indexOf(character) >= 0) {
                    mask |= 1 << requirement;
                }
            }
            byMask.computeIfAbsent(mask, _ -> new StringBuilder()).append(character);
        }
        return byMask.entrySet().stream()
                .map(entry -> new Group(entry.getKey(), entry.getValue().toString()))
                .toList();
    }

    private char[] generate(CryptoService cryptoService) {
        int[] remaining = requirements.stream().mapToInt(Requirement::count).toArray();
        int[] capacity = groups.stream()
                .mapToInt(group -> Math.min(length, group.characters().length() * maximumOccurrences))
                .toArray();
        int[] selected = new int[groups.size()];
        if (!selectGroups(remaining, capacity, selected, length, new HashSet<>())) {
            throw new CmException(CmErrorCode.INVALID_STATE, "Password policy cannot be satisfied.");
        }

        char[] candidate = new char[length];
        boolean complete = false;
        Map<Character, Integer> occurrences = new HashMap<>();
        try {
            int offset = 0;
            for (int group = 0; group < groups.size(); group++) {
                for (int count = 0; count < selected[group]; count++) {
                    candidate[offset++] =
                            randomCharacter(cryptoService, groups.get(group).characters(), occurrences);
                }
            }
            String alphabet =
                    String.join("", groups.stream().map(Group::characters).toList());
            while (offset < length) {
                candidate[offset++] = randomCharacter(cryptoService, alphabet, occurrences);
            }
            complete = true;
            return candidate;
        } finally {
            if (!complete) {
                ClrUtil.clear(candidate);
            }
        }
    }

    /**
     * 남은 요구량이 있는 제약 하나를 고르고 이를 만족하는 모든 문자 그룹을 탐색한다.
     * 가능한 구성에서 해당 제약을 만족하는 문자는 반드시 존재하므로 문자 순서와 무관하게 탐색할 수 있다.
     */
    private boolean selectGroups(int[] remaining, int[] capacity, int[] selected, int slots, Set<String> impossible) {
        int target = -1;
        int smallestSpare = Integer.MAX_VALUE;
        for (int requirement = 0; requirement < remaining.length; requirement++) {
            if (remaining[requirement] == 0) {
                continue;
            }
            int available = 0;
            for (int group = 0; group < groups.size(); group++) {
                if (groups.get(group).satisfies(requirement)) {
                    available += capacity[group];
                }
            }
            if (remaining[requirement] > slots || remaining[requirement] > available) {
                return false;
            }
            int spare = available - remaining[requirement];
            if (spare < smallestSpare) {
                target = requirement;
                smallestSpare = spare;
            }
        }
        if (target < 0) {
            return true;
        }

        String state = Arrays.toString(remaining) + Arrays.toString(capacity);
        if (impossible.contains(state) || !hasSufficientCombinedCapacity(remaining, capacity, slots)) {
            return false;
        }

        List<Integer> choices = new ArrayList<>();
        for (int group = 0; group < groups.size(); group++) {
            if (capacity[group] > 0 && groups.get(group).satisfies(target)) {
                choices.add(group);
            }
        }
        // 교집합 문자가 여러 제약을 충족하면 먼저 고려하고, 실패할 때 다른 그룹의 배치를 탐색한다.
        choices.sort(Comparator.comparingInt(group -> -coverage(groups.get(group), remaining)));
        for (int group : choices) {
            int[] next = remaining.clone();
            for (int requirement = 0; requirement < next.length; requirement++) {
                if (next[requirement] > 0 && groups.get(group).satisfies(requirement)) {
                    next[requirement]--;
                }
            }
            capacity[group]--;
            selected[group]++;
            if (selectGroups(next, capacity, selected, slots - 1, impossible)) {
                return true;
            }
            capacity[group]++;
            selected[group]--;
        }
        impossible.add(state);
        return false;
    }

    private int coverage(Group group, int[] remaining) {
        int count = 0;
        for (int requirement = 0; requirement < remaining.length; requirement++) {
            if (remaining[requirement] > 0 && group.satisfies(requirement)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 요구 집합의 부분집합마다 남은 위치가 충족할 수 있는 최대 요구량을 계산하여
     * 탐색 전에 양립 불가능한 정책을 제거한다.
     */
    private boolean hasSufficientCombinedCapacity(int[] remaining, int[] capacity, int slots) {
        for (int subset = 1; subset < (1 << remaining.length); subset++) {
            int required = 0;
            for (int requirement = 0; requirement < remaining.length; requirement++) {
                if ((subset & (1 << requirement)) != 0) {
                    required += remaining[requirement];
                }
            }
            int[] byCoverage = new int[remaining.length + 1];
            for (int group = 0; group < groups.size(); group++) {
                int coverage = Integer.bitCount(subset & groups.get(group).mask());
                byCoverage[coverage] += capacity[group];
            }
            int available = 0;
            int availableSlots = slots;
            for (int coverage = byCoverage.length - 1; coverage > 0 && availableSlots > 0; coverage--) {
                int count = Math.min(byCoverage[coverage], availableSlots);
                available += coverage * count;
                availableSlots -= count;
            }
            if (required > available) {
                return false;
            }
        }
        return true;
    }

    private char randomCharacter(CryptoService cryptoService, String characters, Map<Character, Integer> occurrences) {
        List<Character> choices = new ArrayList<>();
        for (int index = 0; index < characters.length(); index++) {
            char character = characters.charAt(index);
            if (occurrences.getOrDefault(character, 0) < maximumOccurrences) {
                choices.add(character);
            }
        }
        if (choices.isEmpty()) {
            throw new CmException(CmErrorCode.INVALID_STATE, "Password policy cannot be satisfied.");
        }
        char selected = choices.get(cryptoService.getRandomInt(1, choices.size())[0]);
        occurrences.merge(selected, 1, Integer::sum);
        return selected;
    }
}
