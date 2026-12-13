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
    private final JButton aiButton = new JButton("人机对战：关");
    private final JLabel aiStatus = new JLabel("人机对战：关");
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

        setContentPane(boardPanel);
        setSize(1000,1000);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    public void setController(ChessController controller) {
        this.controller = controller;
        controller.setAfterMove(this::maybeAiMove);
    }

    private void toggleAi() {
        aiEnabled = !aiEnabled;
        aiButton.setText(aiEnabled ? "人机对战：开" : "人机对战：关");
        if (controller != null) {
            controller.setHumanSide(aiEnabled ? true : null);
        }
        maybeAiMove();
        updateAiStatus();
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
        AiPlayer.Difficulty level = (AiPlayer.Difficulty) difficultyBox.getSelectedItem();
        aiStatus.setText("电脑思考中...（" + level + "）");
        new Thread(() -> {
            int[] move = AiPlayer.chooseMove(board, false, level);
            SwingUtilities.invokeLater(() -> {
                aiThinking = false;
                aiButton.setEnabled(true);
                importButton.setEnabled(true);
                difficultyBox.setEnabled(true);
                if (aiEnabled && !board.isGameOver() && !board.isRedTurn() && move != null) {
                    board.tryMove(move[0], move[1], move[2], move[3]);
                    boardPanel.showSelection(-1, -1);
                }
                updateAiStatus();
            });
        }, "xiangqi-ai").start();
    }

    private void updateAiStatus() {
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
