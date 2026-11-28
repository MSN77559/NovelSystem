package org.example.ainovelplatform.common;


import cn.hutool.dfa.FoundWord;
import cn.hutool.dfa.WordTree;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;


import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/*敏感词过滤*/

@Slf4j
@Component
public class SensitiveWordFilter {
    private volatile WordTree wordTree ;

    //敏感词字典树初始化
    @PostConstruct
    public void init() throws Exception {
        ClassPathResource resource =
                new ClassPathResource("sensitive-words.txt");

        List<String> words;

        if (!resource.exists()) {
            System.out.println("敏感词文件 sensitive-words.txt 不存在，跳过加载");
            words = List.of();
        } else {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            resource.getInputStream(),
                            StandardCharsets.UTF_8))) {

                words = reader.lines()
                        .map(String::trim)
                        .filter(word -> !word.isEmpty())
                        .collect(Collectors.toList());
            }
        }

        reload(words);

        log.info("敏感词库初始化完成，共加载 " + words.size() + " 个词");
    }

    //更新词数（避免读写线程冲突）
    public synchronized void reload(List<String> words) {
        WordTree newTree = new WordTree();
        newTree.addWords(words);
        this.wordTree = newTree;
    }

    /**
     * 自动替换敏感词
     */
    public String filter(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        WordTree tree = wordTree;
        List<FoundWord> foundWords = tree.matchAllWords(text);

        if (foundWords.isEmpty()) {
            return text;
        }

        StringBuilder result = new StringBuilder(text);

        for (int i = foundWords.size() - 1; i >= 0; i--) {
            FoundWord word = foundWords.get(i);
            int start = word.getStartIndex();
            int end = word.getEndIndex();

            result.replace(start, end + 1,
                    "*".repeat(end - start + 1));
        }

        return result.toString();
    }
}