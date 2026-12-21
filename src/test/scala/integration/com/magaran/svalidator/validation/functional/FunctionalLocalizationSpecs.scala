package integration.com.magaran.svalidator.validation.functional

import java.util.Locale
import java.util.ResourceBundle

import scala.annotation.unused

import com.magaran.svalidator.validation.functional.FunctionalValidator
import com.magaran.svalidator.validation.Invalid
import com.magaran.svalidator.validation.Localizer
import testUtils.Observes

case class Person(firstName: String, lastName: String, age: Int)
case class RegistrationData(emailAlreadyExists: Boolean)

object MyLocalizer extends Localizer {
  def localize(input: String): String = input match {
    case "required.field" => "Field is required"
    case other            => other
  }
}

/** The localization page's functional validator sample: the context is the `Localizer`. */
object LocalizingContextSample {

  case class RequestContext(locale: Locale) extends Localizer {
    private val messages = ResourceBundle.getBundle("messages", locale)

    def localize(input: String): String = if (messages.containsKey(input)) messages.getString(input) else input
  }

  class PersonFunctionalValidator extends FunctionalValidator[Person, RegistrationData, RequestContext, Unit] {

    override def validate(instance: Person, inputData: RegistrationData)(
      using ctx: RequestContext
    ): Either[Invalid, Unit] =
      WhenValidating(instance)
        .withSuccessData(())
        .withRules( // ctx is used as the Localizer automatically
          For(_.firstName)
            must (_.nonEmpty) withMessage "required.field"
        )
  }
}

/** The functional validators guide's context, which is not a `Localizer`. */
object PlainContextSample {

  case class RequestContext(isAdmin: Boolean)

  class PersonFunctionalValidator extends FunctionalValidator[Person, RegistrationData, RequestContext, Unit] {

    override def validate(instance: Person, inputData: RegistrationData)(
      using ctx: RequestContext
    ): Either[Invalid, Unit] =
      WhenValidating(instance)
        .withSuccessData(())
        .withRules(
          For(_.firstName)
            must (_.nonEmpty) withMessage "required.field"
        )
  }

  class FixedLocalizerValidator extends FunctionalValidator[Person, RegistrationData, RequestContext, Unit] {

    override def validate(instance: Person, inputData: RegistrationData)(
      using ctx: RequestContext
    ): Either[Invalid, Unit] =
      WhenValidating(instance)
        .withSuccessData(())
        .withRules(
          For(_.firstName)
            must (_.nonEmpty) withMessage "required.field"
        )(using MyLocalizer)
  }
}

/** What the localization page promises of functional validators: `withRules` resolves its `Localizer` inside the
  * validator, so a context that is a `Localizer` or an explicit one localizes, and a `given Localizer` at the caller of
  * `validate` does not reach it (Jhin, PR #12, finding 5).
  */
class FunctionalLocalizationSpecs extends Observes {

  val person    = Person("", "Smith", 15)
  val inputData = RegistrationData(emailAlreadyExists = false)

  private def messagesOf(result: Either[Invalid, Unit]): List[String] = {
    result match {
      case Left(invalid) => invalid.validationFailures.map(_.messageParts.messageKey)
      case Right(_)      => fail("Expected an Invalid")
    }
  }

  describe("when a functional validator's context is the Localizer") {
    val context = LocalizingContextSample.RequestContext(Locale.forLanguageTag("es"))
    val result  = LocalizingContextSample.PersonFunctionalValidator().validate(person, inputData)(using context)

    it("should localize with the context's message bundle") {
      messagesOf(result) shouldBe List("Campo requerido")
    }
  }

  describe("when a functional validator's context is not a Localizer") {
    val context = PlainContextSample.RequestContext(isAdmin = false)

    describe("and only the caller of validate gives a Localizer") {
      @unused given Localizer = MyLocalizer

      val result = PlainContextSample.PersonFunctionalValidator().validate(person, inputData)(using context)

      it("should keep the message key") {
        messagesOf(result) shouldBe List("required.field")
      }
    }

    describe("and the validator passes MyLocalizer to withRules") {
      val result = PlainContextSample.FixedLocalizerValidator().validate(person, inputData)(using context)

      it("should localize with MyLocalizer") {
        messagesOf(result) shouldBe List("Field is required")
      }
    }
  }
}
