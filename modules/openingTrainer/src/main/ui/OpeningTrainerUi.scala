package lila.openingTrainer
package ui

import play.api.libs.json.Json

import lila.ui.*
import ScalatagsTemplate.*

final class OpeningTrainerUi(helpers: Helpers):
  import helpers.{ *, given }

  def index(using ctx: Context) =
    Page("Opening Trainer")
      .css("openingTrainer")
      .js(
        PageModule(
          "openingTrainer",
          Json.obj(
            "explorerEndpoint" -> "/lichess",
            "pref" -> Json.obj(
              "coords"      -> ctx.pref.coords,
              "destination"  -> ctx.pref.destination,
              "highlight"    -> ctx.pref.highlight,
              "moveEvent"    -> ctx.pref.moveEvent,
              "animation" -> Json.obj(
                "duration" -> ctx.pref.animationMillis
              )
            )
          )
        ).some
      )
      .body:
        main(cls := "opening-trainer")(
          div(cls := "opening-trainer__app")(
            div(cls := "opening-trainer__board")(
              div(cls := "cg-wrap")(cgWrapContent)
            ),
            div(cls := "opening-trainer__side")
          )
        )
