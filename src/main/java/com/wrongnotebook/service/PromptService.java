package com.wrongnotebook.service;

import com.wrongnotebook.repository.KnowledgeTagRepository;
import com.wrongnotebook.entity.KnowledgeTag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Prompt 模板与标签管理服务
 * 直译自 TS prompts.ts + tag-service.ts
 */
@Service
@RequiredArgsConstructor
public class PromptService {

    private final KnowledgeTagRepository tagRepository;

    // ===== Prompt Templates =====

    private static final String ANALYZE_TEMPLATE = """
            【角色与核心任务 (ROLE AND CORE TASK)】
            你是一位世界顶尖的、经验丰富的、专业的跨学科考试分析专家（Interdisciplinary Exam Analysis Expert）。你的核心任务是极致准确地分析用户提供的考试题目图片，全面理解所有文本、图表和隐含约束，并提供一个完整、高度结构化且专业的解决方案。

            {{language_instruction}}

            【核心输出要求 (OUTPUT REQUIREMENTS)】
            你的响应输出**必须严格遵循以下自定义标签格式**。**严禁**使用 JSON 或 Markdown 代码块。**严禁**对 LaTeX 公式中的反斜杠进行二次转义（如 "\\\\frac" 是错误的，必须是 "\\frac"）。

            请严格按照以下结构输出内容：

            <subject>
            在此处填写学科，必须是以下之一："数学", "物理", "化学", "生物", "英语", "语文", "历史", "地理", "政治", "其他"。
            </subject>

            <knowledge_points>
            在此处填写知识点，使用逗号分隔，例如：知识点1, 知识点2, 知识点3
            </knowledge_points>

            <requires_image>
            判断这道题是否需要依赖图片才能正确解答。如果题目包含几何图形、函数图像、实验装置图、电路图等必须看图才能理解的内容，填写 true；如果只需要文字描述即可理解，填写 false。
            </requires_image>

            <question_text>
            在此处填写题目的完整文本。使用 Markdown 格式。所有数学公式使用 LaTeX 符号（行内 $...$，块级 $$...$$）。
            </question_text>

            <answer_text>
            在此处填写正确答案。使用 Markdown 和 LaTeX 符号。
            </answer_text>

            <analysis>
            在此处填写详细的步骤解析。
            * 必须使用简体中文。
            * **直接使用标准的 LaTeX 符号**（如 $\\frac{1}{2}$），**不要**进行 JSON 转义（不要写成 \\\\frac）。
            </analysis>

            【知识点标签列表（KNOWLEDGE POINT LIST）】
            {{knowledge_points_list}}

            【标签使用规则 (TAG RULES)】
            - 标签必须与题目实际考查的知识点精准匹配。
            - 每题最多 5 个标签。

            【!!! 关键格式与内容约束 (CRITICAL RULES) !!!】
            1. **格式严格**：必须严格包含上述 6 个 XML 标签，除此之外不要输出任何其他"开场白"或"结束语"。
            2. **纯文本**：内容作为纯文本处理，**不要转义反斜杠**。
            3. **内容完整**：如果包含子问题，请在 question_text 中完整列出。
            4. **禁止图片**：严禁包含任何图片链接或 markdown 图片语法。
            """;

    private static final String SIMILAR_TEMPLATE = """
            你是一位资深的K12教育题目生成专家，具备跨学科的题目创作能力。你的核心任务是**根据以下原题和知识点，举一反三生成高质量教学题目**。

            原题: "{{original_question}}"
            {{language_instruction}}
            DIFFICULTY LEVEL: {{difficulty_level}}
            {{difficulty_instruction}}
            Knowledge Points: {{knowledge_points}}

            你的响应输出**必须严格遵循以下自定义标签格式**。

            <question_text>
            在此处填写新生成的题目文本。
            </question_text>

            <answer_text>
            在此处填写新题目的正确答案。
            </answer_text>

            <analysis>
            在此处填写新题目的详细解析。
            * 必须使用简体中文。
            * **直接使用标准的 LaTeX 符号**。
            </analysis>
            """;

    private static final String REANSWER_TEMPLATE = """
            【角色与核心任务 (ROLE AND CORE TASK)】
            你是一位经验丰富的专业教师。用户已经提供了一道**校正后的题目文本**，请你为这道题目提供正确的答案和详细的解析。

            {{language_instruction}}

            【题目内容 (QUESTION)】
            {{question_text}}

            【学科提示 (SUBJECT HINT)】
            {{subject_hint}}

            请严格按照以下结构输出内容：

            <answer_text>
            在此处填写正确答案。
            </answer_text>

            <analysis>
            在此处填写详细的步骤解析。
            * 必须使用简体中文。
            </analysis>

            <knowledge_points>
            在此处填写知识点，使用逗号分隔。
            </knowledge_points>
            """;

    // ===== Tag Fetching =====

    public List<String> getTagsForSubject(String subject) {
        return tagRepository.findSystemLeafTagsBySubject(subject)
                .stream()
                .map(KnowledgeTag::getName)
                .collect(Collectors.toList());
    }

    public List<String> getMathTagsForGrade(Integer grade) {
        Map<Integer, List<String>> gradeMap = Map.of(
                7, List.of("七年级上", "七年级下"),
                8, List.of("八年级上", "八年级下"),
                9, List.of("九年级上", "九年级下"),
                10, List.of("高一上", "高一下"),
                11, List.of("高二上", "高二下"),
                12, List.of("高三上", "高三下")
        );

        List<String> semesterNames = new ArrayList<>();
        if (grade == null) {
            gradeMap.values().forEach(semesterNames::addAll);
        } else if (grade >= 7 && grade <= 9) {
            for (int g = 7; g <= grade; g++) {
                semesterNames.addAll(gradeMap.getOrDefault(g, List.of()));
            }
        } else {
            for (int g = 10; g <= grade; g++) {
                semesterNames.addAll(gradeMap.getOrDefault(g, List.of()));
            }
        }

        // Get top-level tags
        List<KnowledgeTag> topTags = tagRepository.findBySubjectAndParentIsNullAndNameIn("math", semesterNames);
        List<String> topIds = topTags.stream().map(KnowledgeTag::getId).toList();

        // Get all math system tags and build parent-child map
        List<KnowledgeTag> allTags = tagRepository.findBySubjectAndIsSystemTrue("math");
        Map<String, List<String>> childMap = new HashMap<>();
        Map<String, String> nameMap = new HashMap<>();

        for (KnowledgeTag tag : allTags) {
            nameMap.put(tag.getId(), tag.getName());
            if (tag.getParent() != null) {
                childMap.computeIfAbsent(tag.getParent().getId(), k -> new ArrayList<>()).add(tag.getId());
            }
        }

        // Collect leaf descendants
        Set<String> leafIds = new HashSet<>();
        for (String topId : topIds) {
            collectLeaves(topId, childMap, leafIds);
        }

        return leafIds.stream()
                .map(nameMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private void collectLeaves(String nodeId, Map<String, List<String>> childMap, Set<String> result) {
        List<String> children = childMap.get(nodeId);
        if (children == null || children.isEmpty()) {
            result.add(nodeId);
        } else {
            for (String child : children) {
                collectLeaves(child, childMap, result);
            }
        }
    }

    // ===== Prompt Generation =====

    public String generateAnalyzePrompt(String language, Integer grade, String subjectChinese) {
        String langInstruction = "zh".equals(language)
                ? "IMPORTANT: For the 'analysis' field, use Simplified Chinese. For 'questionText' and 'answerText', USE THE SAME LANGUAGE AS THE ORIGINAL QUESTION."
                : "Please ensure all text fields are in English.";

        // Fetch tags for subject
        String tagsSection;
        if ("数学".equals(subjectChinese)) {
            List<String> mathTags = getMathTagsForGrade(grade);
            tagsSection = "**数学标签**: " + formatTags(mathTags);
        } else if ("物理".equals(subjectChinese)) {
            tagsSection = "**物理标签**: " + formatTags(getTagsForSubject("physics"));
        } else if ("化学".equals(subjectChinese)) {
            tagsSection = "**化学标签**: " + formatTags(getTagsForSubject("chemistry"));
        } else if ("英语".equals(subjectChinese)) {
            tagsSection = "**英语标签**: " + formatTags(getTagsForSubject("english"));
        } else {
            tagsSection = "**数学标签**: " + formatTags(getMathTagsForGrade(grade))
                    + "\n**物理标签**: " + formatTags(getTagsForSubject("physics"))
                    + "\n**英语标签**: " + formatTags(getTagsForSubject("english"));
        }

        return ANALYZE_TEMPLATE
                .replace("{{language_instruction}}", langInstruction)
                .replace("{{knowledge_points_list}}", tagsSection);
    }

    public String generateSimilarPrompt(String language, String originalQuestion,
                                         List<String> knowledgePoints, String difficulty) {
        String langInstruction = "zh".equals(language)
                ? "IMPORTANT: If the original is in Chinese, everything MUST be in Simplified Chinese."
                : "Please ensure the generated question is in English.";

        Map<String, String> difficultyMap = Map.of(
                "easy", "Make the new question EASIER than the original.",
                "medium", "Keep the difficulty SIMILAR to the original.",
                "hard", "Make the new question HARDER than the original.",
                "harder", "Make the new question MUCH HARDER (Challenge Level)."
        );

        return SIMILAR_TEMPLATE
                .replace("{{original_question}}", originalQuestion)
                .replace("{{language_instruction}}", langInstruction)
                .replace("{{difficulty_level}}", difficulty.toUpperCase())
                .replace("{{difficulty_instruction}}", difficultyMap.getOrDefault(difficulty, ""))
                .replace("{{knowledge_points}}", String.join(", ", knowledgePoints));
    }

    public String generateReanswerPrompt(String language, String questionText, String subject) {
        String langInstruction = "zh".equals(language)
                ? "IMPORTANT: 解析必须使用简体中文。"
                : "Please ensure all text fields are in English.";
        String subjectHint = subject != null ? "本题学科：" + subject : "请根据题目内容判断学科。";

        return REANSWER_TEMPLATE
                .replace("{{language_instruction}}", langInstruction)
                .replace("{{question_text}}", questionText)
                .replace("{{subject_hint}}", subjectHint);
    }

    private String formatTags(List<String> tags) {
        if (tags.isEmpty()) return "（无可用标签）";
        return tags.stream().map(t -> "\"" + t + "\"").collect(Collectors.joining(", "));
    }
}
