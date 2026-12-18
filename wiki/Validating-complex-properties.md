<p align="center"><a href="Table-of-Contents.md">Table of Contents</a></p>
<p align="center"><a href="Functional-validators.md">Functional Validators</a> &lt; Validating Complex Properties &gt; <a href="Validating-multiple-fields.md">Validating Multiple Fields</a></p>

The `For` method allows validation of any property and assigns error messages to a field name. For complex structures,
`SimpleValidator` also supports `Option[A]`, `Seq[A]`, the non-empty collections `NonEmptyVec[A]` and `NonEmptySet[A]`
of [non-empty](https://github.com/magaransoft/non-empty), and delegating validation to other validators.

```scala
override def validate(using instance: Person) = WithRules(
  ForOptional(_.notes)
    must (_.length <= 32) withMessage "Notes can't have more than 32 characters",

  ForEach(_.tasksCompletedByMonth)
    must (_ >= 0) withMessage "Must be a positive number",

  ForComponent(_.primaryAddress)
    validateUsing new AddressValidator,

  ForOptionalComponent(_.emergencyPhoneNumber)
    validateUsing new PhoneNumberValidator,

  ForEachComponent(_.otherAddresses)
    validateUsing new AddressValidator
)
```

- `ForOptional` validates only if the option is defined.
- `ForEach` validates each element of a sequence, a `NonEmptyVec` or a `NonEmptySet`, and indexes errors (e.g.
  `tasksCompletedByMonth[0]`). On a `NonEmptySet` the index follows the set's iteration order.
- `ForComponent` delegates validation to another `Validator` and prefixes errors with the field name.
- `ForOptionalComponent` and `ForEachComponent` do the same for optional components and for sequences or non-empty
  collections of components.
- Each takes the field name from the property it selects. For an arbitrary expression, use its `Rule` form
  (`RuleForEach`, `RuleForEachComponent`, ...) and name the field with `ForField`.
- A `RuleForEach` or `RuleForEachComponent` expression that gives a `String` or an `Array` needs `.toSeq`
  (`RuleForEach(_.code.toSeq) ForField "code"`): with a `Seq` and a non-empty form to choose from, Scala no longer
  converts the value to a `Seq` on its own.

Up next: [Validating multiple fields](Validating-multiple-fields.md)
