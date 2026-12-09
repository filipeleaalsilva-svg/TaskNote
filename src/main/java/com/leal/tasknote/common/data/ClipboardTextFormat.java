package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;

import java.util.UUID;

/**
 * Importacao (Ctrl+V) e exportacao (.txt / Ctrl+C) de paginas de checklist em texto puro/Markdown.
 */
public final class ClipboardTextFormat {

    private ClipboardTextFormat() {
    }

    public static String exportPageToText(TaskPage page) {
        if (page == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(page.getTitle()).append("\n");
        for (TaskEntry task : page.getTasks()) {
            sb.append(task.isChecked() ? "- [x] " : "- [ ] ").append(task.getTitle());
            if (task.getMultiplier() > 1) {
                sb.append(" (").append(task.getMultiplier()).append("x)");
            } else if (task.getRequiredCount() > 0) {
                sb.append(" (").append(task.getRequiredCount()).append(")");
            }
            sb.append("\n");
            for (TaskEntry sub : task.getSubtasks()) {
                int eff = sub.getEffectiveRequiredCount(task.getMultiplier());
                sb.append("  ").append(sub.isChecked() ? "- [x] " : "- [ ] ").append(sub.getTitle());
                if (eff > 0) {
                    sb.append(" (").append(eff).append(")");
                }
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * Importa multiplas linhas de texto ou Markdown (- [ ] / - [x] / indentacao para subtarefas)
     * para dentro da pagina informada. Retorna o total de entradas adicionadas.
     */
    public static int importTextToPage(TaskPage page, String rawText, int maxTasks, int maxSubtasks) {
        if (page == null || rawText == null || rawText.trim().isEmpty()) {
            return 0;
        }
        String normalized = rawText.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n");

        int added = 0;
        TaskEntry lastParent = page.getTasks().isEmpty()
            ? null
            : page.getTasks().get(page.getTasks().size() - 1);

        for (int i = 0; i < lines.length; i++) {
            String rawLine = lines[i];
            if (rawLine.trim().isEmpty()) {
                continue;
            }

            // Ignora cabecalhos Markdown (# Titulo)
            String trimmed = rawLine.trim();
            if (trimmed.startsWith("#")) {
                continue;
            }

            boolean indented = isIndentedLine(rawLine);
            ParsedLine parsed = parseChecklistLine(trimmed);
            if (parsed.title.isEmpty()) {
                continue;
            }

            TaskEntry entry = new TaskEntry(UUID.randomUUID().toString(), parsed.title);
            entry.setChecked(parsed.checked);

            if (indented && lastParent != null) {
                if (lastParent.addSubtask(entry, maxSubtasks) != null) {
                    lastParent.setExpanded(true);
                    added++;
                }
            } else {
                if (page.addTask(entry, maxTasks) != null) {
                    lastParent = entry;
                    added++;
                }
            }
        }
        return added;
    }

    private static boolean isIndentedLine(String rawLine) {
        if (rawLine.startsWith("\t") || rawLine.startsWith("  ")) {
            return true;
        }
        return false;
    }

    private static final class ParsedLine {
        final String title;
        final boolean checked;

        ParsedLine(String title, boolean checked) {
            this.title = title;
            this.checked = checked;
        }
    }

    private static ParsedLine parseChecklistLine(String trimmed) {
        String working = trimmed;
        boolean checked = false;

        // Remove marcador inicial de lista (- , * , + )
        if (working.startsWith("- ") || working.startsWith("* ") || working.startsWith("+ ")) {
            working = working.substring(2).trim();
        }

        // Detecta checkbox [ ], [x], [X]
        if (working.startsWith("[ ]")) {
            checked = false;
            working = working.substring(3).trim();
        } else if (working.startsWith("[x]") || working.startsWith("[X]")) {
            checked = true;
            working = working.substring(3).trim();
        }

        return new ParsedLine(ClipboardData.truncateTitle(working), checked);
    }
}
