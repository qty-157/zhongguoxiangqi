# zhongguoxiangqi（中国象棋）

Java Swing 实现的中国象棋课程项目。两人协作：**成员 A** 负责棋规与对局状态（`model` 包），**成员 B** 负责界面、账号与存档（`view` / `controller` 包）。

## 环境要求

- JDK 21
- IntelliJ IDEA（任意 Java IDE 亦可）
- 无 Maven / Gradle，无第三方依赖

## 快速开始

**IntelliJ IDEA**：`File → Open` 选择项目根目录，运行 `edu.sustech.xiangqi.Main`（已内置名为 `Main` 的运行配置）。

**命令行**：

```bash
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")
java -cp out edu.sustech.xiangqi.Main
```

## 项目结构

```
src/main/java/edu/sustech/xiangqi/
├── Main.java                    # 程序入口
├── controller/
│   └── ChessController.java     # 控制器（成员 B）
├── model/                       # 成员 A：棋规与对局状态
│   ├── Board.java               # 棋盘、走法校验、将军/终局、历史、快照恢复
│   ├── MoveRecord.java          # 单步走棋记录
│   ├── GameSnapshot.java        # 存档快照（文本序列化与校验）
│   ├── ChessManual.java         # 棋谱解析与导入
│   ├── AiPlayer.java            # 人机对战电脑棋手
│   └── *Piece.java              # 七类棋子走法
└── view/                        # 成员 B：Swing 界面
    ├── BoardPanel.java
    └── ChessFrame.java           # 含「导入棋谱」与「人机对战」按钮
manual/                          # 示例棋谱
├── example-chinese.txt          # 中文记谱
└── example-iccs.txt             # 坐标格式（同一局）
```

## 坐标约定

- 棋盘 10 行 × 9 列，`row` 取值 0~9，`col` 取值 0~8
- **红方在下方**（九宫 row 7~9），黑方在上方（九宫 row 0~2），红方先行
- 红兵向 row 减小方向前进，黑卒向 row 增大方向前进
- `tryMove(fr, fc, tr, tc)` 中 `f` = from，`t` = to

## 成员 A 已实现接口（供成员 B 对接）

### 棋盘与走棋

| 方法 | 说明 |
| --- | --- |
| `Board()` / `reset()` | 红先、32 子复位、清空历史与终局状态；对局中或结束后均可调用 |
| `boolean tryMove(int fr, int fc, int tr, int tc)` | 尝试走棋。自动校验回合、棋子归属、越界、送将、将帅照面；成功才换手并记历史，失败返回 `false` |
| `boolean isInside(int row, int col)` | 坐标是否在棋盘内 |
| `Piece getPieceAt(int row, int col)` | 取该位置棋子，空格返回 `null` |
| `boolean isRedTurn()` | 当前是否红方走 |
| `boolean isInCheck(boolean red)` | 该方是否被将军 |
| `List<int[]> getLegalMoves(boolean red)` | 列出该方全部合法走法，每项为 `[fr, fc, tr, tc]` |
| `Board copyForSearch()` | 生成只含棋子与回合的轻量副本，供走法模拟，不影响原棋盘 |

### 终局与历史

| 方法 | 说明 |
| --- | --- |
| `boolean isGameOver()` | 对局是否结束 |
| `GameResult getResult()` | `ONGOING` / `RED_WIN` / `BLACK_WIN` / `DRAW` |
| `String getResultReason()` | 结束原因，如「将死」「困毙」「认输」「和棋」 |
| `Boolean getWinnerIsRed()` | 胜方是否红方；和棋或未结束返回 `null` |
| `List<MoveRecord> getHistory()` | 完整走棋历史（只读视图） |
| `MoveRecord getLastMove()` | 上一步记录，无则返回 `null` |
| `void resign(boolean red)` | 该方认输 |
| `boolean requestDraw(boolean byRed)` | 提和；双方都提和时返回 `true` 并判和 |
| `void cancelDraw(boolean byRed)` | 撤回提和 |
| `boolean hasDrawRequest(boolean byRed)` | 该方是否已提和 |

`MoveRecord` 提供 `getFromRow()` / `getFromCol()` / `getToRow()` / `getToCol()` / `getMovedPiece()` / `getCapturedPiece()` / `hasCapture()`，用于状态栏显示上一步和吃子信息。

### 存读档

```java
GameSnapshot snap = board.exportSnapshot();   // 导出
String text = snap.toText();                  // 写入存档文件
GameSnapshot loaded = GameSnapshot.fromText(text);
boolean ok = board.restore(loaded);           // 校验并恢复，非法数据返回 false 且棋局不变
```

`GameSnapshot` 含盘面、回合、完整历史、将军状态、结果与原因。`restore()` 会从开局重放历史做一致性校验，防止篡改或损坏的存档破坏棋局。

### 棋谱导入

`ChessManual.importTo(board, text)`：把棋谱文本逐步重放到临时棋盘，**全部合法才一次性替换当前局面**；任何一步出错，当前对局保持不变，返回值里带出错步数与原因。

支持四类文本，前两类可在同一份棋谱里混用：

| 格式 | 示例 | 说明 |
| --- | --- | --- |
| 中文记谱 | `炮二平五 马8进7 前炮进四` | 红方汉字数字、黑方阿拉伯数字；支持「前 / 后」标记 |
| ICCS 风格坐标 | `h7e7 h0g2` | 列 `a`~`i` = 0~8 列，**行号直接是本项目的 `row` 0~9**（不是 ICCS 标准行序） |
| 项目内部坐标 | `7,7-7,4` / `(7,7)->(7,4)` | 调试用 |
| 存档文本 | `GameSnapshot.toText()` 的输出 | 整份文件必须是存档，直接走 `restore()` |

文本里允许：回合序号（`1.` / `1．`）、结果标记（`1-0` / `0-1` / `*`）、`#` `//` `;` 行注释、`{...}` 段注释、PGN 头信息行、空行。界面按 UTF-8 读取，检测到乱码时自动按 GBK 重试。

**界面操作**：运行程序后点棋盘左上角「导入棋谱」按钮，选择 `.txt` 棋谱文件即可。成功提示导入步数，失败提示第几步出错，且棋局保持原样。

**代码调用**：

```java
String text = Files.readString(path, StandardCharsets.UTF_8);
ChessManual.ImportResult r = ChessManual.importTo(board, text);
if (!r.isSuccess()) { /* r.getMessage() 是出错原因，board 未变 */ }
```

`ImportResult` 提供 `isSuccess()` / `getMoveCount()` / `getMessage()` / `getMoves()`。

**示例棋谱**：`manual/example-chinese.txt` 与 `manual/example-iccs.txt` 是同一局开局（中炮对屏风马），导入后盘面完全一致，可用来验证两种格式。

## 人机对战

点棋盘右侧「人机对战：关」切换成「开」：**玩家执红先行，电脑执黑自动应手**。按钮下方标签会显示「轮到你走（红）」「电脑思考中...」或终局原因；再点一次关闭，恢复双方都能操作。

### 难度设置

按钮下方的「难度」下拉框可选三档，决定是否向前看几层、以及选点时加多少随机扰动：

| 难度 | 搜索层数 | 随机扰动 | 开局选点耗时（实测） |
| --- | --- | --- | --- |
| 简单 | 1 | 0~400 | ~2ms |
| 普通（默认） | 2 | 0~5 | ~20ms |
| 困难 | 3 | 无 | ~350ms |

层数越多越能算到对手的应手，扰动越大越会「随手」，因此棋力依次增强。难度**下一次电脑走棋时生效**；思考期间下拉框、开关和「导入棋谱」都暂时禁用，避免中途改动盘面。自测中「普通」对「简单」六局全胜，难度区分明显。

### 实现

放在 `model/AiPlayer.java`：按子力估值（车 900 / 炮 450 / 马 400 / 士象 200 / 兵卒 100，过河兵卒 +60，将帅 10000），做 negamax 搜索取最优。候选走法全部来自 `Board.getLegalMoves()`，所以不会走出送将、将帅照面或违规走法；搜索在 `copyForSearch()` 的副本上进行，**不改变真实棋局**。计算放在后台线程 `xiangqi-ai`，不卡 Swing 界面。

```java
int[] move = AiPlayer.chooseMove(board, false);                          // 默认「普通」
int[] move2 = AiPlayer.chooseMove(board, false, AiPlayer.Difficulty.HARD); // 指定难度
if (move != null) {
    board.tryMove(move[0], move[1], move[2], move[3]);
}
```

`chooseMove` 返回 `[fr, fc, tr, tc]`，无合法走法（将死/困毙）时返回 `null`；传 `null` 难度等同「普通」。

与棋谱导入配合：导入后若轮到黑方且人机已开启，电脑会自动接着走。

## 悔棋

界面左侧「悔棋」按钮撤销最后一步：还原起点棋子、终点被吃子、行棋方与将军状态，并清除终局/提和标记；无历史时按钮禁用。

实现为 `model/Board.java` 的 `undo()`（返回 boolean），依赖 `MoveRecord` 新增的 `getMovedPiece()` / `getCapturedPiece()` 取回棋子对象；`ChessFrame.undoMove()` 撤销后调用 `controller.refreshGame()` 清除旧选中并刷新盘面。

人机对战开启时一次撤销两步（电脑应手 + 玩家那步），回到玩家执红走棋，避免撤一步后电脑立刻重新应手；电脑思考期间按钮禁用。棋谱导入、快照导出/恢复的历史与撤销结果保持一致。

## 子力差实时显示与走棋失败原因提示

- **子力差**：仅在人机对战开启时，棋盘右侧显示「子力 红 X / 黑 Y · 差 ±N」，每次落子、悔棋、导入棋谱后实时刷新；关闭人机即隐藏。实现为 `AiPlayer.material(Board, boolean)`，`AiPlayer.evaluate()` 内部复用同一方法，所以界面与 AI 共用一份子力定义（车900/炮450/马400/士象200/兵卒100，过河兵卒 +60，将帅 10000）。
- **失败原因**：点击落子被棋规拒绝时，右侧红色标签显示具体原因（如「马走日，且不能蹩马腿」「不能送将或将帅照面」「现在轮到黑方走棋」）。实现为 `Board.getLastMoveError()`，`tryMove()` 各失败分支经 `failMove()` 记录原因，成功落子与 `reset()` 后清空；`ChessController.setOnMoveFailed()` 在失败时通知界面。AI 搜索在 `copyForSearch()` 副本上进行，不会污染真实棋局的失败原因。

## 成员 B 待实现

- `AccountService`：注册 / 登录 / 游客模式 / 密码校验 / 重启后仍可登录
- `SaveRepository`：档位读写、用户归属、损坏文件不崩溃
- `ChessFrame`：菜单、状态栏、认输 / 提和对话框（已加入「导入棋谱」按钮）
- `ChessController`：重开、状态刷新、选中清理

## Git 协作约定

- 主分支：`main`
- 各自从 `main` 开分支开发，完成后提 Pull Request 合并
- 提交信息写清楚做了什么，例如 `Add account service with guest login`
