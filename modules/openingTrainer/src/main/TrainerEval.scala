package lila.openingTrainer

import chess.{ Color, Square }
import chess.format.{ Fen, StandardFen }
import chess.variant.Standard
import chess.eval.{ Eval as Ev, WinPercent }

import lila.tree.CloudEval

final class TrainerEval(getSinglePvEval: CloudEval.GetSinglePvEval)(using Executor):

  def cpForFen(fen: StandardFen): Fu[Option[Ev.Cp]] =
    chess.format.Fen.read(Standard, fen).so: sit =>
      getSinglePvEval(sit.board.position).map:
        _.flatMap: ce =>
          ce.pvs.head.score.cp

  def cpLoss(fenBefore: StandardFen, fenAfter: StandardFen, color: Color): Fu[Option[Int]] =
    cpForFen(fenBefore).zip(cpForFen(fenAfter)).map:
      case (Some(before), Some(after)) =>
        val diff = color.fold(
          after.value - before.value,
          before.value - after.value
        )
        Some((-diff).atLeast(0))
      case _ => None

  def classifyMove(cpLoss: Option[Int], isBookMove: Boolean, bookRank: Option[Int]): MoveClass =
    if isBookMove then MoveClass.Book
    else
      cpLoss match
        case None => MoveClass.Novel
        case Some(loss) =>
          bookRank match
            case Some(r) if r <= 3 && loss < 20 => MoveClass.Good
            case _ =>
              if loss < 20 then MoveClass.Good
              else if loss < 50 then MoveClass.Inaccuracy
              else if loss < 100 then MoveClass.Mistake
              else MoveClass.Blunder

  def accuracyFromCpLoss(cpLoss: Int): Double =
    val winDiff = cpLossToWinPercentDiff(cpLoss)
    val raw     = 103.1668 * Math.exp(-0.04354 * winDiff) - 3.1669
    (raw + 1).atMost(100).atLeast(0)

  private def cpLossToWinPercentDiff(cpLoss: Int): Double =
    val cpBefore = 30
    val cpAfter  = cpBefore - cpLoss
    val wpBefore = winPercent(cpBefore)
    val wpAfter  = winPercent(cpAfter)
    wpBefore - wpAfter

  private def winPercent(cp: Int): Double =
    val clamped = Math.min(Math.max(-1000, cp), 1000)
    50 + 50 * (2 / (1 + Math.exp(-0.00368208 * clamped)) - 1)
