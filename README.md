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
│   └── *Piece.java              # 七类棋子走法
└── view/                        # 成员 B：Swing 界面
    ├── BoardPanel.java
    └── ChessFrame.java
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

## 成员 B 待实现

- `AccountService`：注册 / 登录 / 游客模式 / 密码校验 / 重启后仍可登录
- `SaveRepository`：档位读写、用户归属、损坏文件不崩溃
- `ChessFrame`：菜单、状态栏、认输 / 提和对话框
- `ChessController`：重开、状态刷新、选中清理

## Git 协作约定

- 主分支：`main`
- 各自从 `main` 开分支开发，完成后提 Pull Request 合并
- 提交信息写清楚做了什么，例如 `Add account service with guest login`
