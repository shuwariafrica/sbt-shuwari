package africa.shuwari.sbt

import sbt.*
import sbt.Keys.scalaVersion
import sbt.librarymanagement.Platform

import africa.shuwari.sbt.ScalacOptionsPluginImport.*

/** Plugin to integrate build modes and compiler options into sbt projects. */
object ScalacOptionsPlugin extends AutoPlugin:

  val autoImport: ScalacOptionsPluginImport.type = ScalacOptionsPluginImport

  override def requires: Plugins = BuildModePlugin
  override def trigger: PluginTrigger = allRequirements

  override def projectSettings: Seq[Setting[?]] = Seq(
    basePackages := Set.empty,
    compilerOptions :=
      ScalacOptions.effectiveOptions(scalaVersion.value,
                                     BuildModePlugin.buildMode.value,
                                     basePackages.value,
                                     javaTarget.value),
    Test / compilerOptions := (Compile / compilerOptions).value.exclude(ScalacOptions.privateExplicitNulls,
                                                                        ScalacOptions.languageStrictEquality),
    Compile / Keys.compile / Keys.scalacOptions ++= Def.settingDyn {
      val options = compilerOptions.value
      Def.setting(options.scalac)
    }.value,
    Test / Keys.compile / Keys.scalacOptions ++= Def.settingDyn {
      val options = (Test / compilerOptions).value
      Def.setting(options.scalac)
    }.value,
    Compile / Keys.compile / Keys.javacOptions ++= javacRelease.value,
    // Built from the configuration's options: an append here would inherit `Compile / compile`'s value through
    // delegation and repeat `--release`.
    Test / Keys.compile / Keys.javacOptions := (Test / Keys.javacOptions).value ++ javacRelease.value
  )

  // None on Scala.js and Scala Native: they link from their own IR and Java library, so a class-file version means
  // nothing there.
  private def javaTarget: Def.Initialize[Option[Int]] = Def.setting {
    val plugin = Keys.sbtPlugin.value
    Keys.platform.value match
      case Platform.jvm => Some(if plugin then ScalacOptions.sbtJavaRelease else ScalacOptions.javaRelease)
      case _            => None
  }

  private def javacRelease: Def.Initialize[List[String]] = Def.setting {
    javaTarget.value.fold(List.empty[String])(release => List("--release", release.toString))
  }
