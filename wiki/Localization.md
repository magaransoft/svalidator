<p align="center"><a href="Table-of-Contents.md">Table of Contents</a></p>
<p align="center"><a href="Type-Based-Enumerations.md">Stable Enums</a> &lt; Localization &gt; <a href="Testing-validators.md">Testing Validators</a></p>

SValidator offers localization through `Invalid`, `BindingResult`, and `BindingAndValidationResult`. A `Valid` result
has no messages to translate, so on a `ValidationResult` you localize the `Invalid` case.

Provide a `Localizer` and call `localize` to translate message keys into localized strings. All formatting values are
preserved and applied after localization.

Binding localizes every failure when it runs, with the `Localizer` in scope: a missing or invalid field, a JSON string
that does not parse, and a rule that fails in a binding validator. `Localizer.NoLocalization` translates nothing and
leaves each failure open to a later `localize`.

```scala
import com.magaran.svalidator.validation.Localizer

object MyLocalizer extends Localizer {
  def localize(input: String): String = input match {
    case "required.field" => "Field is required"
    case other => other
  }
}
```

Usage examples, where `validator` is a `SimpleValidator`:

```scala
val validationResult = validator.validate(using instance) match {
  case invalid: Invalid => invalid.localize(using MyLocalizer)
  case Valid            => Valid
}

given Localizer = MyLocalizer

val bindingResult = new ObjectBinder().bind[Person](source, FieldKey.Root)
val bindingAndValidation = bindingValidator.bindAndValidate(source)
```

If you don't want localization, use `Localizer.NoLocalization`.

Localization in functional validators
=====================================

Functional validators handle localization differently. Instead of calling `.localize()` on the result, `withRules`
takes a `Localizer` as a given and applies it before returning the `Either`. That given is resolved where `withRules`
is called, inside your validator: a `given Localizer` next to the code that calls `validate` doesn't reach it. If no
`Localizer` is in scope there, `Localizer.NoLocalization` is used.

The common pattern is to have your context type implement `Localizer`. Since the context is already a given parameter
in the `validate` method, `withRules` picks it up automatically — no extra wiring needed:

```scala
import java.util.Locale
import java.util.ResourceBundle

import com.magaran.svalidator.validation.Invalid
import com.magaran.svalidator.validation.Localizer
import com.magaran.svalidator.validation.functional.FunctionalValidator

case class RequestContext(locale: Locale) extends Localizer {
  private val messages = ResourceBundle.getBundle("messages", locale)

  def localize(input: String): String = if (messages.containsKey(input)) messages.getString(input) else input
}

class PersonFunctionalValidator
  extends FunctionalValidator[Person, RegistrationData, RequestContext, Unit] {

  override def validate(instance: Person, inputData: RegistrationData)(using ctx: RequestContext)
      : Either[Invalid, Unit] =
    WhenValidating(instance)
      .withSuccessData(())
      .withRules(  // ctx is used as the Localizer automatically
        For(_.firstName)
          must (_.nonEmpty) withMessage "required.field"
      )
}

val context = RequestContext(Locale.forLanguageTag("es"))
val result = PersonFunctionalValidator().validate(person, inputData)(using context)
// result is already localized — no need to call .localize()
```

The sample reads its messages from your application's resources, so those files have to exist: one
`messages_<language>.properties` for each language you serve, and a `messages.properties` as the last resort. For a
locale with no file of its own, Java first tries the JVM's default locale and only then `messages.properties`, so on
servers with different default locales the same request can come back in different languages. If it finds no file it
can use, `ResourceBundle.getBundle` throws `MissingResourceException` when the context is created.

```properties
# src/main/resources/messages.properties
required.field=Field is required

# src/main/resources/messages_es.properties
required.field=Campo requerido
```

This is the intended design for localization in functional validators. To use a fixed `Localizer` instead, pass it to
`withRules` explicitly:

```scala
.withRules(
  For(_.firstName)
    must (_.nonEmpty) withMessage "required.field"
)(using MyLocalizer)
```

Error message key conventions
=============================

SValidator uses string keys as message identifiers throughout validation and binding. These keys are passed to the
`Localizer` for translation, and any format values are applied afterward.

**Validation messages** are provided by you via `withMessage`. You can use literal text or keys for localization:

```scala
For(_.firstName)
  must (_.nonEmpty) withMessage "required.field"
  must (_.length <= 32) withMessage "max.length" withFormat 32
```

After localization, the format values fill the message's `String.format` placeholders (`%s`, `%d`, ...), in order.

**Binding messages** are generated by `BindingLanguageConfig`. The default config uses these keys:

| Key | When used |
|-----|-----------|
| `"required.field"` | No value provided for a required field |
| `"invalid.value"` | Generic invalid value |
| `"invalid.nonempty.string"` | Whitespace-only string when style requires non-empty |
| `"invalid.boolean"` | Value cannot be parsed as boolean |
| `"invalid.integer"` | Value cannot be parsed as integer |
| `"invalid.long"` | Value cannot be parsed as long |
| `"invalid.float"` | Value cannot be parsed as float |
| `"invalid.double"` | Value cannot be parsed as double |
| `"invalid.decimal"` | Value cannot be parsed as BigDecimal |
| `"invalid.date"` | Value cannot be parsed as LocalDate |
| `"invalid.time"` | Value cannot be parsed as LocalTime |
| `"invalid.uuid"` | Value cannot be parsed as UUID |
| `"invalid.enumeration"` | Value does not match any enum id |
| `"invalid.sequence"` | Value cannot be parsed as a sequence |
| `"invalid.json"` | Value cannot be parsed as JSON |
| `"invalid.root.binding"` | Attempted to bind at root level for a type that requires a nested key |

You can customize these keys by implementing `BindingLanguageConfig` (see [Binding configuration](Binding-configuration.md)).

Up next: [Testing validators](Testing-validators.md)
