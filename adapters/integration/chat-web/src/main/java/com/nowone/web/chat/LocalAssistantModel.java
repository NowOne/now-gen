package com.nowone.web.chat;

import java.util.*;
import java.util.regex.Pattern;

/** 단어 겹침을 가중치로 삼아 문장 중심성을 계산한다. 명령을 실행하거나 도구를 호출하지 않는다. */
final class LocalAssistantModel implements ChatAssistantModel {
    private static final Pattern ACTION =
            Pattern.compile("부탁|해\\s*주|해야|까지|예정|요청|할\\s*일|준비|제출|검토|확인해|정리해|TODO", Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME = Pattern.compile("[월화수목금토일]요일|내일|모레|오늘|[0-9]+(?:시|일|:[0-9]+)");

    @Override
    public String name() {
        return "local";
    }

    @Override
    public Selection select(List<String> texts) {
        int n = texts.size();
        List<Set<String>> terms = new ArrayList<>();
        List<Integer> tasks = new ArrayList<>();
        Set<String> dates = new HashSet<>();
        for (String line : texts) {
            if (ACTION.matcher(line).find()) tasks.add(terms.size());
            TIME.matcher(line).results().forEach(r -> dates.add(r.group()));
            Set<String> words =
                    new HashSet<>(Arrays.asList(line.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")));
            words.remove("");
            terms.add(words);
        }
        double[][] weights = new double[n][n];
        double[] total = new double[n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < i; j++) {
                Set<String> both = new HashSet<>(terms.get(i));
                both.retainAll(terms.get(j));
                double similarity = both.size()
                        / (double)
                                Math.max(1, terms.get(i).size() + terms.get(j).size() - both.size());
                weights[i][j] = weights[j][i] = similarity;
                total[i] += similarity;
                total[j] += similarity;
            }
        }
        double[] rank = new double[n];
        Arrays.fill(rank, 1);
        for (int round = 0; round < 12; round++) {
            double[] next = new double[n];
            Arrays.fill(next, 0.15);
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) if (total[j] > 0) next[i] += 0.85 * weights[j][i] * rank[j] / total[j];
            rank = next;
        }
        double[] score = rank;
        List<Integer> highlights = java.util.stream.IntStream.range(0, n)
                .boxed()
                .sorted(Comparator.<Integer>comparingDouble(i -> score[i]).reversed())
                .limit(3)
                .sorted()
                .toList();
        return new Selection(
                highlights,
                tasks,
                dates.size() > 1 ? Reply.CHECK_TIME : tasks.isEmpty() ? Reply.ACK : Reply.CHECK_TASK);
    }
}
