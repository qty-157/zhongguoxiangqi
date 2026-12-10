package edu.sustech.xiangqi.view;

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
        JButton importButton = new JButton("导入棋谱");
        importButton.setBounds(10, 50, 120, 30);
        boardPanel.add(importButton);
        importButton.addActionListener(e -> importManual());

        setContentPane(boardPanel);
        setSize(1000,1000);
        setResizable(false);
        setLocationRelativeTo(null);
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
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "读取棋谱失败：" + ex.getMessage(),
                    "导入失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    public BoardPanel getBoardPanel() {
        return boardPanel;
    }
}
