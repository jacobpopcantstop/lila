package lila.openingTrainer

final class TrainerScoring:

  def computeResult(moves: List[TrainerMove]): TrainerResult =
    val playerMoves = moves
    if playerMoves.isEmpty then
      TrainerResult(
        moves = Nil,
        totalCpLoss = 0,
        averageCpLoss = 0,
        accuracyPercent = 100,
        bookMoveRate = 0,
        topThreeRate = 0,
        weaknesses = Nil,
        score = 100
      )
    else
      val totalCpLoss   = playerMoves.flatMap(_.cpLoss).sum
      val cpLosses      = playerMoves.flatMap(_.cpLoss)
      val averageCpLoss = if cpLosses.nonEmpty then cpLosses.sum.toDouble / cpLosses.size else 0d
      val accuracies    = playerMoves.flatMap(_.accuracyPercent)
      val avgAccuracy   = if accuracies.nonEmpty then accuracies.sum / accuracies.size else 100d
      val bookMoveCount = playerMoves.count(_.isBookMove)
      val bookMoveRate  = bookMoveCount.toDouble / playerMoves.size
      val topThreeCount = playerMoves.count(m => m.bookRank.exists(_ <= 3))
      val topThreeRate  = topThreeCount.toDouble / playerMoves.size
      val weaknesses    = findWeaknesses(playerMoves)
      val score         = computeScore(bookMoveRate, topThreeRate, avgAccuracy, cpLosses)

      TrainerResult(
        moves = playerMoves,
        totalCpLoss = totalCpLoss,
        averageCpLoss = averageCpLoss,
        accuracyPercent = avgAccuracy,
        bookMoveRate = bookMoveRate * 100,
        topThreeRate = topThreeRate * 100,
        weaknesses = weaknesses,
        score = score
      )

  private def computeScore(
      bookMoveRate: Double,
      topThreeRate: Double,
      avgAccuracy: Double,
      cpLosses: List[Int]
  ): Int =
    val bookAdherence = {
      val bookPoints   = bookMoveRate * 100
      val topThreePts  = topThreeRate * 80
      (bookPoints + topThreePts) / 2
    }.atMost(100)

    val accuracy = avgAccuracy

    val consistency =
      if cpLosses.size < 2 then 100d
      else
        val mean   = cpLosses.sum.toDouble / cpLosses.size
        val variance = cpLosses.map(l => Math.pow(l - mean, 2)).sum / cpLosses.size
        val stddev = Math.sqrt(variance)
        (100 - stddev * 2).atLeast(0).atMost(100)

    Math.round(bookAdherence * 0.4 + accuracy * 0.4 + consistency * 0.2).toInt.atLeast(0).atMost(100)

  private def findWeaknesses(moves: List[TrainerMove]): List[Weakness] =
    val mistakes = moves
      .filter(m => m.classification == MoveClass.Mistake || m.classification == MoveClass.Blunder)
      .sortBy(m => -m.cpLoss.getOrElse(0))
      .take(3)

    val weaknesses = mistakes.map: m =>
      val severity = m.classification
      val cpText = m.cpLoss.fold("")(cp => s" (-${cp}cp)")
      Weakness(
        description = s"Move ${(m.ply + 1) / 2}: ${m.playerMoveSan} was a ${severity.toString.toLowerCase}$cpText",
        ply = m.ply,
        severity = severity,
        suggestion = s"The most popular move is ${m.bookMoveSan} (played in ${f"${m.bookMovePopularity}%.0f"}%% of games)"
      )

    val firstNovel = moves.find(_.classification == MoveClass.Novel)
    val novelWeakness = firstNovel.map: m =>
      Weakness(
        description = s"Move ${(m.ply + 1) / 2}: ${m.playerMoveSan} goes out of book",
        ply = m.ply,
        severity = MoveClass.Novel,
        suggestion = s"The main line is ${m.bookMoveSan} (played in ${f"${m.bookMovePopularity}%.0f"}%% of games)"
      )

    weaknesses ++ novelWeakness.toList
