import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertLinesMatch;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import editor.receiver.TextEditorReceiver;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * receiver 层测试：
 * 这里只验证编辑器底层的具体文本操作是否符合 lab1.md 2.2，
 * 不关心命令对象、撤销栈或命令调度。
 *
 * 这组测试同时明确约束了 receiver 的建议接口：
 * 1. TextEditorReceiver()
 * 2. TextEditorReceiver(List<String> lines)
 * 3. List<String> getLines()
 * 4. void append(String text)
 * 5. void insert(int line, int col, String text)
 * 6. void delete(int line, int col, int len)
 * 7. void replace(int line, int col, int len, String text)
 * 8. String show()
 * 9. String show(int startLine, int endLine)
 *
 * 对非法参数，测试约定抛出 IllegalArgumentException。
 */
class TextEditorReceiverTest {

    @Test
    @DisplayName("append: 在文件末尾追加一行文本")
    void appendShouldAddLineAtEnd() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("Hello world"));

        receiver.append("New line");

        assertEquals(List.of("Hello world", "New line"), receiver.getLines());
    }

    @Test
    @DisplayName("append: 空文件追加后应创建第一行")
    void appendShouldWorkForEmptyDocument() {
        TextEditorReceiver receiver = new TextEditorReceiver();

        receiver.append("first");

        assertEquals(List.of("first"), receiver.getLines());
    }

    @Test
    @DisplayName("insert: 可在行中间插入文本")
    void insertShouldInsertBeforeSpecifiedColumn() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcdef"));

        receiver.insert(1, 4, "XYZ");

        assertEquals(List.of("abcXYZdef"), receiver.getLines());
    }

    @Test
    @DisplayName("insert: 允许在行首插入")
    void insertShouldWorkAtBeginningOfLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("world"));

        receiver.insert(1, 1, "hello ");

        assertEquals(List.of("hello world"), receiver.getLines());
    }

    @Test
    @DisplayName("insert: 允许在行尾后一个位置插入")
    void insertShouldWorkAtEndOfLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abc"));

        receiver.insert(1, 4, "def");

        assertEquals(List.of("abcdef"), receiver.getLines());
    }

    @Test
    @DisplayName("insert: 文本包含换行符时应自动拆分为多行")
    void insertShouldSplitLinesWhenTextContainsNewLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcdef"));

        receiver.insert(1, 4, "X\nY");

        assertEquals(List.of("abcX", "Ydef"), receiver.getLines());
    }

    @Test
    @DisplayName("insert: 空文件只允许在 1:1 位置插入")
    void insertShouldRejectNon11PositionForEmptyDocument() {
        TextEditorReceiver receiver = new TextEditorReceiver();
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> receiver.insert(1, 2, "x"));

        assertTrue(ex.getMessage().contains("空文件") || ex.getMessage().contains("1:1"));
    }

    @Test
    @DisplayName("insert: 行号越界应报错")
    void insertShouldRejectOutOfRangeLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abc"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> receiver.insert(2, 1, "x"));

        assertTrue(ex.getMessage().contains("行号") || ex.getMessage().contains("越界"));
    }

    @Test
    @DisplayName("insert: 列号越界应报错")
    void insertShouldRejectOutOfRangeColumn() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abc"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> receiver.insert(1, 5, "x"));

        assertTrue(ex.getMessage().contains("列号") || ex.getMessage().contains("越界"));
    }

    @Test
    @DisplayName("delete: 删除指定位置开始的连续字符")
    void deleteShouldRemoveCharactersInSingleLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("Hello world"));

        receiver.delete(1, 7, 5);

        assertEquals(List.of("Hello "), receiver.getLines());
    }

    @Test
    @DisplayName("delete: 删除长度为 0 时应保持内容不变")
    void deleteZeroLengthShouldKeepContentUnchanged() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abc"));

        receiver.delete(1, 2, 0);

        assertEquals(List.of("abc"), receiver.getLines());
    }

    @Test
    @DisplayName("delete: 删除到行尾边界应成功")
    void deleteShouldAllowRemovingExactlyToEndOfLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcdef"));

        receiver.delete(1, 4, 3);

        assertEquals(List.of("abc"), receiver.getLines());
    }

    @Test
    @DisplayName("delete: 删除长度超过该行剩余字符数应报错")
    void deleteShouldRejectLengthPastEndOfLine() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcdef"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> receiver.delete(1, 4, 4));

        assertTrue(ex.getMessage().contains("行尾") || ex.getMessage().contains("越界"));
    }

    @Test
    @DisplayName("delete: 不允许跨行删除")
    void deleteShouldRejectCrossLineDelete() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abc", "def"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> receiver.delete(1, 3, 2));

        assertTrue(ex.getMessage().contains("行尾") || ex.getMessage().contains("跨行") || ex.getMessage().contains("越界"));
    }

    @Test
    @DisplayName("replace: 应等效于先 delete 再 insert")
    void replaceShouldReplaceSpecifiedRange() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("fast fox"));

        receiver.replace(1, 1, 4, "slow");

        assertEquals(List.of("slow fox"), receiver.getLines());
    }

    @Test
    @DisplayName("replace: 用空串替换应等同于删除")
    void replaceWithEmptyStringShouldBehaveLikeDelete() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("fast fox"));

        receiver.replace(1, 1, 4, "");

        assertEquals(List.of(" fox"), receiver.getLines());
    }

    @Test
    @DisplayName("replace: 替换文本可包含换行符")
    void replaceShouldSupportInsertedNewLines() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("abcXYZdef"));

        receiver.replace(1, 4, 3, "1\n2");

        assertEquals(List.of("abc1", "2def"), receiver.getLines());
    }

    @Test
    @DisplayName("show: 不带参数时显示全文")
    void showShouldDisplayWholeDocument() {
        TextEditorReceiver receiver = new TextEditorReceiver(
                List.of("Hello world", "This is line 2", "This is line 3"));

        String output = receiver.show();

        assertLinesMatch(List.of("1: Hello world", "2: This is line 2", "3: This is line 3"), normalize(output));
    }

    @Test
    @DisplayName("show: 指定范围时只显示对应行")
    void showShouldDisplaySpecifiedRange() {
        TextEditorReceiver receiver = new TextEditorReceiver(
                List.of("Hello world", "This is line 2", "This is line 3"));

        String output = receiver.show(1, 2);

        assertLinesMatch(List.of("1: Hello world", "2: This is line 2"), normalize(output));
    }

    @Test
    @DisplayName("show: 单行范围应只返回一行")
    void showShouldSupportSingleLineRange() {
        TextEditorReceiver receiver = new TextEditorReceiver(List.of("a", "b", "c"));

        String output = receiver.show(2, 2);

        assertLinesMatch(List.of("2: b"), normalize(output));
    }

    private List<String> normalize(String output) {
        return output.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
