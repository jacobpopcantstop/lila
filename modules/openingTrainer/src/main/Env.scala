package lila.openingTrainer

import com.softwaremill.macwire.*
import com.softwaremill.tagging.*
import play.api.Configuration
import play.api.libs.ws.StandaloneWSClient

import lila.memo.CacheApi
import lila.tree.CloudEval

@Module
final class Env(
    appConfig: Configuration,
    cacheApi: CacheApi,
    ws: StandaloneWSClient,
    getSinglePvEval: CloudEval.GetSinglePvEval
)(using Executor, Scheduler):

  private val explorerEndpoint =
    appConfig.get[String]("explorer.endpoint").taggedWith[ExplorerEndpoint]

  private lazy val explorer = wire[TrainerExplorer]
  private lazy val eval     = wire[TrainerEval]
  private lazy val scoring  = wire[TrainerScoring]
  lazy val api: TrainerApi  = wire[TrainerApi]

trait ExplorerEndpoint
