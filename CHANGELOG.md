# Changelog

All notable changes to **svalidator** are documented here, one entry per published version, newest first. The format
is derived from [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

Pre-1.0 semantic-versioning caveat: breaking changes may land in any `0.x` version and are called out in a leading
**Breaking** section of the affected entry. From 1.0.0 on, that section retires — major versions alone carry the
breaking signal.

## [Unreleased]

## [0.3.0] — 2026-12-21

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

### Fixed

- **Localizing binding failures** (#11): binding now localizes a JSON string that does not parse with the `Localizer`
  in scope, like every other failure; it used to keep the raw `invalid.json` key. And `Localizer.NoLocalization` no
  longer marks a binding failure as localized, so a later `localize` translates it, as it already did for a rule that
  failed.
- **Documentation** (#11): corrected the README and wiki examples for the current API. Among the fixes: `For` takes
  its field name from the selector and has no `ForField`; binding goes through a `new ObjectBinder()` instance, since
  only its companion object is internal; a custom `BindingLanguageConfig` is set through
  `BindingConfig.languageConfig` and exports the messages it keeps from the default one; binding localizes with the
  `Localizer` in scope while it runs; a functional validator's `Localizer` is resolved inside the validator.

[Unreleased]: https://github.com/magaransoft/svalidator/compare/v0.3.0..HEAD
[0.3.0]: https://github.com/magaransoft/svalidator/compare/v0.2.0..v0.3.0
