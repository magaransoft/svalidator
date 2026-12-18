<p align="center"><a href="Table-of-Contents.md">Table of Contents</a></p>
<p align="center"><a href="Validation-metadata.md">Validation Metadata</a> &lt; Values Map to Object Binding &gt; <a href="Custom-binders.md">Custom Binders</a></p>

Aside from validation, a common operation is converting input data into a typed object and then validating it.
SValidator provides a binding system that supports both values maps and JSON sources.

Binding sources
===============

Binding operates on a `Source`:

- `ValuesMap` for `Map[String, Seq[String]]`
- `JsonCursor` for JSON strings

Binding goes through an `ObjectBinder`, which uses a `TypedBinder[A]` to bind an instance of `A`. Create one with
`new ObjectBinder()`: it normalizes the source's keys before binding (`tags.0` reads as `tags[0]`), and localizes the
result's messages with the `Localizer` in scope.

```scala
import com.magaran.svalidator.binding.*
import com.magaran.svalidator.binding.binders.special.ObjectBinder
import com.magaran.svalidator.binding.binders.TypedBinder
import com.magaran.svalidator.binding.config.BindingConfig
import com.magaran.svalidator.validation.Localizer
import com.magaran.svalidator.FieldKey

case class Person(firstName: String, lastName: String, age: Int) derives TypedBinder

given BindingConfig = BindingConfig.default
given BindingContext = BindingContext.empty
given Localizer = Localizer.NoLocalization

val dataMap = Map("firstName" -> Seq("John"), "lastName" -> Seq("Smith"), "age" -> Seq("15"))
val source = ValuesMap(dataMap)

val binder = new ObjectBinder()
val result = binder.bind[Person](source, FieldKey.Root)
```

To bind and validate in one step, use a binding validator instead (see [Binding validators](Binding-validators.md)).

Binding results
===============

The result is a `BindingResult[A]`:

- `BindingPass(value)` on success
- `BindingFailure(fieldErrors, cause)` on failure

You can pattern match to get the value or errors.

TypedBinder
===========

`TypedBinder[A]` is the type class used by the binding system. SValidator includes givens for primitives,
collections (`Option`, `List`, `Vector`, `Array`, `Set`) and can derive binders for case classes and stable enums.

You can derive binders by:

```scala
case class Person(firstName: String, lastName: String, age: Int) derives TypedBinder
```

or by providing a `given`:

```scala
given TypedBinder[Person] = TypedBinder.derived
```

For JSON binding, use `bindJson`. A string that is not valid JSON gives a `BindingFailure` under `invalid.json`:

```scala
val json = """{"firstName":"John","lastName":"Smith","age":15}"""
val result = binder.bindJson[Person](json, FieldKey.Root)
```

Up next: [Custom binders](Custom-binders.md)
