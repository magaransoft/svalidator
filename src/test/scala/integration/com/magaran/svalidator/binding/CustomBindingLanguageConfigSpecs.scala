package integration.com.magaran.svalidator.binding

import java.time.format.DateTimeFormatter

import com.magaran.svalidator.binding.*
import com.magaran.svalidator.binding.binders.special.ObjectBinder
import com.magaran.svalidator.binding.binders.TypedBinder
import com.magaran.svalidator.binding.config.BindingConfig
import com.magaran.svalidator.binding.config.BindingLanguageConfig
import com.magaran.svalidator.config.BooleanValuesMapBindingStyle
import com.magaran.svalidator.config.StringBindingStyle
import com.magaran.svalidator.validation.Localizer
import com.magaran.svalidator.validation.MessageParts
import com.magaran.svalidator.FieldKey
import com.magaran.svalidator.NestedFieldKey
import testUtils.Observes

/** The wiki's `BindingLanguageConfig` sample, verbatim: two messages defined, the rest exported from the default. */
object SpanishBindingMessages extends BindingLanguageConfig {
  private val default = BindingLanguageConfig.defaultConfig
  export default.{ invalidIntegerMessage as _, noValueProvidedMessage as _, * }

  def noValueProvidedMessage(fieldKey: FieldKey) =
    MessageParts("campo.requerido", Nil)
  def invalidIntegerMessage(fieldKey: NestedFieldKey, fieldValue: String) =
    MessageParts("entero.invalido", List(fieldValue))
}

case class SignupForm(name: String, age: Int, active: Boolean) derives TypedBinder

/** What the wiki's binding configuration page promises of a custom `BindingLanguageConfig`: the sample compiles,
  * binding reads it from the `BindingConfig`'s `languageConfig`, the messages it defines replace the default ones and
  * the exported ones keep the default keys (Jhin, PR #12, finding 2).
  */
class CustomBindingLanguageConfigSpecs extends Observes {

  given BindingConfig = new BindingConfig {
    val dateFormatter: DateTimeFormatter                           = DateTimeFormatter.ISO_LOCAL_DATE
    val timeFormatter: DateTimeFormatter                           = DateTimeFormatter.ISO_LOCAL_TIME
    val stringBindingStyle: StringBindingStyle                     = StringBindingStyle.InvalidateFullWhitespacePreserveWhitespaces
    val booleanValuesMapBindingStyle: BooleanValuesMapBindingStyle = BooleanValuesMapBindingStyle.BindMissingAsFalse
    val languageConfig: BindingLanguageConfig                      = SpanishBindingMessages
  }
  given BindingContext = BindingContext.empty
  given Localizer      = Localizer.NoLocalization

  val sut = new ObjectBinder()

  private def errorKeysOf(source: Map[String, Seq[String]]): List[(String, String)] = {
    sut.bind[SignupForm](ValuesMap(source), FieldKey.Root) match {
      case failure: BindingFailure =>
        failure.fieldErrors.map(error => (error.fieldKey.toString, error.messageParts.messageKey))
      case BindingPass(value) => fail(s"Expected a failure, got $value")
    }
  }

  describe("when binding with the wiki's SpanishBindingMessages as the language config") {

    describe("and a number field is missing") {
      val errorKeys = errorKeysOf(Map("name" -> Seq("Ana"), "active" -> Seq("true")))

      it("should use the message the config defines") {
        errorKeys shouldBe List(("age", "campo.requerido"))
      }
    }

    describe("and an integer is not valid") {
      val errorKeys = errorKeysOf(Map("name" -> Seq("Ana"), "age" -> Seq("thirty"), "active" -> Seq("true")))

      it("should use the message the config defines") {
        errorKeys shouldBe List(("age", "entero.invalido"))
      }
    }

    describe("and a boolean is not valid") {
      val errorKeys = errorKeysOf(Map("name" -> Seq("Ana"), "age" -> Seq("30"), "active" -> Seq("maybe")))

      it("should use the default message the config exports") {
        errorKeys shouldBe List(("active", "invalid.boolean"))
      }
    }
  }
}
