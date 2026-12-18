# Changelog

All notable changes to **svalidator** are documented here, one entry per published version, newest first. The format
is derived from [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

Pre-1.0 semantic-versioning caveat: breaking changes may land in any `0.x` version and are called out in a leading
**Breaking** section of the affected entry. From 1.0.0 on, that section retires — major versions alone carry the
breaking signal.

## [Unreleased]

### Breaking

- **Scala 3.9.0 or later** (#7): svalidator now depends on non-empty, which is built with Scala 3.9.0.
- **A `RuleForEach` or `RuleForEachComponent` expression that gives a `String` or an `Array`** (#7) no longer compiles
  as it is: with a `Seq` and a non-empty form to choose from, Scala no longer converts the value to a `Seq` on its own.
  Add `.toSeq`, as in `RuleForEach(_.code.toSeq) ForField "code"`; failures keep their indexes. The macro forms
  (`ForEach`, `ForEachComponent`) never accepted such a property.

### Added

- **Non-empty collections in list rules** (#7): `ForEach`, `RuleForEach`, `ForEachComponent` and
  `RuleForEachComponent` take a `NonEmptyVec` or a `NonEmptySet` of [non-empty](https://github.com/magaransoft/non-empty)
  (`com.magaran:non-empty_3` 0.1.0), through their common parent `NonEmptyIterableOnce`. On a `NonEmptySet`, failures
  are indexed in the set's iteration order.

[Unreleased]: https://github.com/magaransoft/svalidator/compare/v0.2.0..HEAD
