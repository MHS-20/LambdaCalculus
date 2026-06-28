ThisBuild / scalaVersion := "3.3.1"
ThisBuild / version := "0.1.0"
ThisBuild / organization := "lc"

lazy val root = (project in file("."))
  .settings(
    name := "lc",
    libraryDependencies ++= Seq(
    ),
    scalacOptions ++= Seq("-deprecation", "-feature"),
  )
