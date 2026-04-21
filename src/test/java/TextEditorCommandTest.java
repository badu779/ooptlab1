import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import editor.command.AppendCommand;
import editor.command.DeleteCommand;
import editor.command.InsertCommand;
import editor.command.ReplaceCommand;
import editor.command.ShowCommand;
import editor.receiver.TextEditorReceiver;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * command 层测试：
 * 这里把 command 当成对 receiver 的一层封装，重点验证：
 * 1. execute 是否按构造时携带的参数触发对应编辑行为
 * 2. undo 是否正确撤销本次命令造成的修改
 * 3. 非编辑命令不会额外改动文本状态
 *
 * 具体的插入/删除/替换边界规则已经在 receiver 测试中覆盖，
 * command 测试不重复穷举全部文本编辑细节，而是验证“命令这一层”是否工作正常。
 *
 * 这组测试明确约束了 command 的建议构造参数：
 * 1. new AppendCommand(TextEditorReceiver receiver, String text)
 * 2. new InsertCommand(TextEditorReceiver receiver, int line, int col, String text)
 * 3. new DeleteCommand(TextEditorReceiver receiver, int line, int col, int len)
 * 4. new ReplaceCommand(TextEditorReceiver receiver, int line, int col, int len, String text)
 * 5. new ShowCommand(TextEditorReceiver receiver)
 * 6. new ShowCommand(TextEditorReceiver receiver, int startLine, int endLine)
 *
 * 编辑命令提供：
 * 1. void execute()
 * 2. void undo()
 *
 * ShowCommand 提供：
 * 1. String execute()
 */
class TextEditorCommandTest {

    @Test
    @DisplayName("AppendCommand.execute: 应按命令参数触发追加")
    void appendCommandShouldAppendOneLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("Hello world"));
        AppendCommand command = new AppendCommand(receiver, "New line");

        command.execute();

        assertEquals(List.of("Hello world", "New line"), receiver.getLines());
    }

    @Test
    @DisplayName("AppendCommand.undo: 应撤销本次命令带来的修改")
    void appendCommandUndoShouldRestorePreviousContent() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("Hello world"));
        AppendCommand command = new AppendCommand(receiver, "New line");

        command.execute();
        command.undo();

        assertEquals(List.of("Hello world"), receiver.getLines());
    }

    @Test
    @DisplayName("InsertCommand.execute: 应按命令中记录的位置和文本执行插入")
    void insertCommandShouldInsertText() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcdef"));
        InsertCommand command = new InsertCommand(receiver, 1, 4, "XYZ");

        command.execute();

        assertEquals(List.of("abcXYZdef"), receiver.getLines());
    }

    @Test
    @DisplayName("InsertCommand.undo: 应仅撤销本次插入")
    void insertCommandUndoShouldRemoveInsertedText() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcdef"));
        InsertCommand command = new InsertCommand(receiver, 1, 4, "XYZ");

        command.execute();
        command.undo();

        assertEquals(List.of("abcdef"), receiver.getLines());
    }

    @Test
    @DisplayName("InsertCommand.execute: receiver 拒绝非法参数时应向上传递异常")
    void insertCommandShouldRejectInvalidPositionForEmptyDocument() {
        TextEditorReceiver receiver = new TextEditorReceiver();
        InsertCommand command = new InsertCommand(receiver, 1, 2, "x");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, command::execute);

        assertTrue(ex.getMessage().contains("空文件") || ex.getMessage().contains("1:1"));
    }

    @Test
    @DisplayName("DeleteCommand.execute: 应按命令参数触发删除")
    void deleteCommandShouldDeleteRange() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("Hello world"));
        DeleteCommand command = new DeleteCommand(receiver, 1, 7, 5);

        command.execute();

        assertEquals(List.of("Hello "), receiver.getLines());
    }

    @Test
    @DisplayName("DeleteCommand.undo: 应恢复本次删除前的内容")
    void deleteCommandUndoShouldRestoreDeletedText() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("Hello world"));
        DeleteCommand command = new DeleteCommand(receiver, 1, 7, 5);

        command.execute();
        command.undo();

        assertEquals(List.of("Hello world"), receiver.getLines());
    }

    @Test
    @DisplayName("DeleteCommand.execute: receiver 抛出的删除异常不应被吞掉")
    void deleteCommandShouldRejectDeletingPastLineEnd() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcdef"));
        DeleteCommand command = new DeleteCommand(receiver, 1, 4, 4);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, command::execute);

        assertTrue(ex.getMessage().contains("行尾") || ex.getMessage().contains("越界"));
    }

    @Test
    @DisplayName("ReplaceCommand.execute: 应按命令参数完成替换")
    void replaceCommandShouldReplaceRange() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("fast fox"));
        ReplaceCommand command = new ReplaceCommand(receiver, 1, 1, 4, "slow");

        command.execute();

        assertEquals(List.of("slow fox"), receiver.getLines());
    }

    @Test
    @DisplayName("ReplaceCommand.undo: 应恢复到命令执行前状态")
    void replaceCommandUndoShouldRestoreOriginalContent() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("fast fox"));
        ReplaceCommand command = new ReplaceCommand(receiver, 1, 1, 4, "slow");

        command.execute();
        command.undo();

        assertEquals(List.of("fast fox"), receiver.getLines());
    }

    @Test
    @DisplayName("ReplaceCommand.execute: 空串替换在命令层也应可正常执行")
    void replaceCommandShouldSupportEmptyReplacement() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("fast fox"));
        ReplaceCommand command = new ReplaceCommand(receiver, 1, 1, 4, "");

        command.execute();

        assertEquals(List.of(" fox"), receiver.getLines());
    }

    @Test
    @DisplayName("ShowCommand.execute: 显示命令不应修改 receiver 状态")
    void showCommandShouldNotModifyDocument() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("a", "b", "c"));
        List<String> before = receiver.getLines();
        ShowCommand command = new ShowCommand(receiver, 1, 2);

        String result = command.execute();

        assertEquals(before, receiver.getLines());
        assertTrue(result.contains("1: a"));
        assertTrue(result.contains("2: b"));
    }

    @Test
    @DisplayName("多个命令对象: 每个命令都应只撤销自己的修改")
    void eachCommandShouldUndoOnlyItsOwnChange() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abc"));
        InsertCommand insertCommand = new InsertCommand(receiver, 1, 4, "def");
        ReplaceCommand replaceCommand = new ReplaceCommand(receiver, 1, 1, 3, "XYZ");

        insertCommand.execute();
        replaceCommand.execute();
        assertEquals(List.of("XYZdef"), receiver.getLines());

        replaceCommand.undo();
        assertEquals(List.of("abcdef"), receiver.getLines());

        insertCommand.undo();
        assertEquals(List.of("abc"), receiver.getLines());
    }
}
