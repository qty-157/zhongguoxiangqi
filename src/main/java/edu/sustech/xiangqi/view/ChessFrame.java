package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.model.AiPlayer;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.ChessManual;

import javax.swing.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ChessFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final Board board;
    private final BoardPanel boardPanel;
    private final JButton importButton = new JButton("导入棋谱");
    private final JButton undoButton = new JButton("悔棋");
    private final JButton aiButton = new JButton("人机对战：关");
    private final JLabel aiStatus = new JLabel("人机对战：关");
    private final JLabel hintLabel = new JLabel("");
    private final JLabel materialLabel = new JLabel("");
    private final JLabel difficultyLabel = new JLabel("难度");
    private final JComboBox<AiPlayer.Difficulty> difficultyBox =
            new JComboBox<>(AiPlayer.Difficulty.values());

    private ChessController controller;
    private boolean aiEnabled = false;
    private boolean aiThinking = false;

    public ChessFrame(Board board) {
        super("中国象棋");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.board = board;
        boardPanel = new BoardPanel(board);
        boardPanel.setLayout(null);  // 关键：关闭布局管理器

        JButton button = new JButton("Click");
        button.setBounds(10, 10, 80, 30);  // x, y, width, height
        boardPanel.add(button);
        JLabel label=new JLabel("Sample");
        label.setBounds(100, 10, 80, 30);
        boardPanel.add(label);
        button.addActionListener(e->{
            label.setText("Click");
        });

        // 棋谱导入：选择文本文件，逐步重放校验成功后一次性替换当前局面
        importButton.setBounds(10, 50, 120, 30);
        boardPanel.add(importButton);
        importButton.addActionListener(e -> importManual());

        // 悔棋：撤销最后一步；人机模式下一次撤两步，回到玩家走棋
        undoButton.setBounds(10, 90, 120, 30);
        boardPanel.add(undoButton);
        undoButton.addActionListener(e -> undoMove());
        updateUndoButton();

        // 人机对战：玩家执红，电脑执黑，电脑在后台线程思考；放在棋盘右侧空白处避免遮挡
        aiButton.setBounds(500, 10, 140, 30);
        boardPanel.add(aiButton);
        aiButton.addActionListener(e -> toggleAi());
        aiStatus.setBounds(500, 50, 220, 30);
        boardPanel.add(aiStatus);

        // 难度：下一次电脑走棋时生效，思考过程中不可切换
        difficultyLabel.setBounds(500, 90, 40, 30);
        boardPanel.add(difficultyLabel);
        difficultyBox.setBounds(540, 90, 120, 30);
        difficultyBox.setSelectedItem(AiPlayer.Difficulty.NORMAL);
        boardPanel.add(difficultyBox);

        // 走棋失败原因：由控制器在 tryMove 返回 false 时触发
        hintLabel.setBounds(500, 130, 300, 30);
        hintLabel.setForeground(new java.awt.Color(0xB8, 0x3B, 0x3B));
        boardPanel.add(hintLabel);

        // 子力差：仅在人机对战模式下显示
        materialLabel.setBounds(500, 170, 300, 30);
        materialLabel.setVisible(false);
        boardPanel.add(materialLabel);

        setContentPane(boardPanel);
        setSize(1000,1000);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    public void setController(ChessController controller) {
        this.controller = controller;
        controller.setAfterMove(() -> {
            hintLabel.setText("");
            updateMaterial();
            maybeAiMove();
        });
        controller.setOnMoveFailed(this::showMoveError);
    }

    /** 显示棋规拒绝这次走棋的具体原因。 */
    private void showMoveError() {
        String reason = board.getLastMoveError();
        hintLabel.setText(reason.isEmpty() ? "" : "走棋失败：" + reason);
    }

    /** 子力差实时显示，仅人机对战模式下可见；与 AiPlayer 共用同一份子力估值。 */
    private void updateMaterial() {
        if (!aiEnabled) {
            materialLabel.setVisible(false);
            return;
        }
        materialLabel.setVisible(true);
        int red = AiPlayer.material(board, true);
        int black = AiPlayer.material(board, false);
        int diff = red - black;
        materialLabel.setText("子力 红 " + red + " / 黑 " + black
                + " · 差 " + (diff > 0 ? "+" : "") + diff);
    }

    private void toggleAi() {
        aiEnabled = !aiEnabled;
        aiButton.setText(aiEnabled ? "人机对战：开" : "人机对战：关");
        if (controller != null) {
            controller.setHumanSide(aiEnabled ? true : null);
        }
        maybeAiMove();
        updateAiStatus();
        updateUndoButton();
    }

    /** 轮到黑方且开启人机时，让电脑走一步；计算放在后台线程避免卡住界面。 */
    private void maybeAiMove() {
        if (!aiEnabled || aiThinking || board.isGameOver() || board.isRedTurn()) {
            return;
        }
        aiThinking = true;
        aiButton.setEnabled(false);
        importButton.setEnabled(false);
        difficultyBox.setEnabled(false);
        undoButton.setEnabled(false);
        AiPlayer.Difficulty level = (AiPlayer.Difficulty) difficultyBox.getSelectedItem();
        aiStatus.setText("电脑思考中...（" + level + "）");
        new Thread(() -> {
            int[] move = AiPlayer.chooseMove(board, false, level);
            SwingUtilities.invokeLater(() -> {
                aiThinking = false;
                aiButton.setEnabled(true);
                importButton.setEnabled(true);
                difficultyBox.setEnabled(true);
                updateUndoButton();
                if (aiEnabled && !board.isGameOver() && !board.isRedTurn() && move != null) {
                    board.tryMove(move[0], move[1], move[2], move[3]);
                    boardPanel.showSelection(-1, -1);
                }
                updateAiStatus();
            });
        }, "xiangqi-ai").start();
    }

    private void updateAiStatus() {
        updateMaterial();
        if (aiThinking) {
            return; // 保留「电脑思考中...」
        }
        if (!aiEnabled) {
            aiStatus.setText("人机对战：关");
        } else if (board.isGameOver()) {
            aiStatus.setText("对局结束：" + board.getResultReason());
        } else {
            aiStatus.setText(board.isRedTurn() ? "轮到你走（红）" : "电脑走（黑）");
        }
    }

    /** 悔棋：撤销最后一步；人机模式下再撤电脑那步，回到玩家（红方）走棋。 */
    private void undoMove() {
        if (aiThinking || board.getHistory().isEmpty()) {
            return;
        }
        board.undo();
        if (aiEnabled && !board.isRedTurn() && !board.getHistory().isEmpty()) {
            board.undo();
        }
        if (controller != null) {
            controller.refreshGame();
        }
        boardPanel.repaint();
        updateUndoButton();
        updateAiStatus();
    }

    private void updateUndoButton() {
        undoButton.setEnabled(!aiThinking && !board.getHistory().isEmpty());
    }

    private void importManual() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Path path = chooser.getSelectedFile().toPath();
            byte[] bytes = Files.readAllBytes(path);
            String text = new String(bytes, StandardCharsets.UTF_8);
            // 兼容 Windows 记事本另存的 GBK/ANSI 文本
            if (text.indexOf('\uFFFD') >= 0) {
                text = new String(bytes, Charset.forName("GBK"));
            }
            ChessManual.ImportResult result = ChessManual.importTo(board, text);
            boardPanel.showSelection(-1, -1);
            JOptionPane.showMessageDialog(this, result.getMessage(),
                    result.isSuccess() ? "导入成功" : "导入失败",
                    result.isSuccess() ? JOptionPane.INFORMATION_MESSAGE
                            : JOptionPane.ERROR_MESSAGE);
            maybeAiMove();
            updateUndoButton();
            updateAiStatus();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "读取棋谱失败：" + ex.getMessage(),
                    "导入失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    public BoardPanel getBoardPanel() {
        return boardPanel;
    }
}
