package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

// 处理点击和选中状态
public class ChessController extends MouseAdapter {
    private final Board board;
    private final BoardPanel boardPanel;

    // 默认 -1 没有选中任何棋子
    private int selectedRow = -1;
    private int selectedCol = -1;
    // null 表示双方都能操作；非 null 表示只允许玩家操作该颜色（人机对战）
    private Boolean humanRed = null;
    private Runnable afterMove = null;
    private Runnable onMoveFailed = null;

    public ChessController(Board board, BoardPanel boardPanel) {
        this.board = board;
        this.boardPanel = boardPanel;
    }

    /** 人机对战时限制玩家只能走指定颜色；传 null 恢复双方可操作。 */
    public void setHumanSide(Boolean red) {
        humanRed = red;
        clearSelection();
    }

    /** 玩家成功走棋后的回调，用来触发电脑应手。 */
    public void setAfterMove(Runnable callback) {
        afterMove = callback;
    }

    /** 走棋被棋规拒绝时的回调，界面据此显示具体原因。 */
    public void setOnMoveFailed(Runnable callback) {
        onMoveFailed = callback;
    }

    /** 重开、导入、悔棋后清除旧选中状态。 */
    public void refreshGame() {
        clearSelection();
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (!SwingUtilities.isLeftMouseButton(event)) {
            return;
        }

        Point position = boardPanel.getIntersectionAt(event.getX(), event.getY());
        if (position != null) {
            handleClick(position.y, position.x);
        }
    }

    private void handleClick(int row, int col) {
        if (humanRed != null && board.isRedTurn() != humanRed) {
            return;
        }
        if (row == selectedRow && col == selectedCol) {
            clearSelection();
            return;
        }

        Piece clickedPiece = board.getPieceAt(row, col);
        if (selectedRow == -1) {
            if (clickedPiece != null) {
                select(row, col);
            }
            return;
        }

        // 点击另一枚己方棋子时切换选择
        Piece selectedPiece = board.getPieceAt(selectedRow, selectedCol);
        if (clickedPiece != null && selectedPiece != null
                && clickedPiece.isRed() == selectedPiece.isRed()) {
            select(row, col);
            return;
        }

        // 移动失败时保留选择，用户可以继续选择其他落点
        if (board.tryMove(selectedRow, selectedCol, row, col)) {
            clearSelection();
            if (afterMove != null) {
                afterMove.run();
            }
        } else if (onMoveFailed != null) {
            onMoveFailed.run();
        }
    }

    private void select(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        boardPanel.showSelection(row, col);
    }

    private void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        boardPanel.showSelection(-1, -1);
    }
}
