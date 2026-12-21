package integration.com.magaran.svalidator.validation.localization

import com.magaran.svalidator.validation.simple.SimpleValidator
import com.magaran.svalidator.validation.Invalid
import com.magaran.svalidator.validation.Localizer
import com.magaran.svalidator.validation.ResultWithoutData
import com.magaran.svalidator.validation.Valid
import testUtils.Observes

case class Person(firstName: String, lastName: String, age: Int)

object MyLocalizer extends Localizer {
  def localize(input: String): String = input match {
    case "required.field" => "Field is required"
    case other            => other
  }
}

class PersonValidator extends SimpleValidator[Person] {

  override def validate(using instance: Person) = WithRules(
    For(_.firstName)
      must (_.nonEmpty) withMessage "required.field"
  )
}

/** What the localization page promises of its `validate` match: with `validator` a `SimpleValidator`, matching
  * `Invalid` and `Valid` covers every result (this file compiles under `-Werror`), a failure comes back localized and a
  * success stays `Valid` (Jhin, PR #12, finding 6).
  */
class SimpleValidatorLocalizationSpecs extends Observes {

  val validator = PersonValidator()

  private def localizedResultFor(instance: Person): ResultWithoutData = {
    // The page's match, verbatim.
    val validationResult = validator.validate(using instance) match {
      case invalid: Invalid => invalid.localize(using MyLocalizer)
      case Valid            => Valid
    }
    validationResult
  }

  describe("when localizing a simple validator's result with the page's match") {

    describe("and the person fails a rule") {
      val result = localizedResultFor(Person("", "Smith", 15))

      it("should give the localized message") {
        result match {
          case invalid: Invalid =>
            invalid.validationFailures.map(_.messageParts.messageKey) shouldBe List("Field is required")
          case Valid => fail("Expected an Invalid")
        }
      }
    }

    describe("and the person passes every rule") {
      val result = localizedResultFor(Person("John", "Smith", 15))

      it("should stay Valid") {
        result shouldBe Valid
      }
    }
  }
}
