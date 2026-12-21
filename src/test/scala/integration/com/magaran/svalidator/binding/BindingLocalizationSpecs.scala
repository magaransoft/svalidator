package integration.com.magaran.svalidator.binding

import com.magaran.svalidator.binding.*
import com.magaran.svalidator.binding.binders.special.ObjectBinder
import com.magaran.svalidator.binding.binders.TypedBinder
import com.magaran.svalidator.binding.config.BindingConfig
import com.magaran.svalidator.validation.binding.BindingAndValidationResult
import com.magaran.svalidator.validation.binding.BindingValidator
import com.magaran.svalidator.validation.binding.BoundAndValid
import com.magaran.svalidator.validation.binding.Failure
import com.magaran.svalidator.validation.Localizer
import com.magaran.svalidator.validation.ResultWithoutData
import com.magaran.svalidator.FieldKey
import testUtils.Observes

// The wiki's `Person`, `MyLocalizer` and `PersonBindingValidator`, as scalafmt formats them.

case class Person(firstName: String, lastName: String, age: Int) derives TypedBinder

object MyLocalizer extends Localizer {
  def localize(input: String): String = input match {
    case "required.field" => "Field is required"
    case other            => other
  }
}

class PersonBindingValidator extends BindingValidator[Person] {
  override def validate(using instance: Person): ResultWithoutData = WithRules(
    For(_.firstName)
      must (_.nonEmpty) withMessage "First name is required"
  )
}

object FailureMessagesLocalizer extends Localizer {
  def localize(input: String): String = input match {
    case "required.field" => "Field is required"
    case "invalid.json"   => "The JSON is not valid"
    case "min.age"        => "Must be 18 or older"
    case other            => other
  }
}

class AdultBindingValidator extends BindingValidator[Person] {
  override def validate(using instance: Person): ResultWithoutData = WithRules(
    For(_.age)
      must (_ >= 18) withMessage "min.age"
  )
}

/** What the wiki's binding validators and localization pages promise: `bindAndValidate` runs with the three givens
  * the page shows; binding localizes every failure, a field error, a JSON string that does not parse or a failed rule,
  * with the `Localizer` in scope while it runs (Jhin, PR #12, finding 4); and `Localizer.NoLocalization` marks
  * nothing, so a later `localize` translates each of them (Jhin, PR #12, round 2, finding 1).
  */
class BindingLocalizationSpecs extends Observes {

  given BindingConfig  = BindingConfig.default
  given BindingContext = BindingContext.empty

  val personBindingValidator = PersonBindingValidator()
  val adultBindingValidator  = AdultBindingValidator()
  val missingAge             = ValuesMap(Map("firstName" -> Seq("John"), "lastName" -> Seq("Smith")))
  val minor                  = ValuesMap(Map("firstName" -> Seq("John"), "lastName" -> Seq("Smith"), "age" -> Seq("15")))
  val badJson                = "{bad"

  private def bindingMessagesOf(result: BindingResult[Person]): List[String] = {
    result match {
      case failure: BindingFailure => failure.fieldErrors.map(_.messageParts.messageKey)
      case BindingPass(value)      => fail(s"Expected a failure, got $value")
    }
  }

  private def validationMessagesOf(result: BindingAndValidationResult[Person]): List[String] = {
    result match {
      case failure: Failure[?]     => failure.failures.map(_.messageParts.messageKey)
      case valid: BoundAndValid[?] => fail(s"Expected a failure, got $valid")
    }
  }

  describe("when binding and validating with the givens the binding validators page shows") {
    given Localizer = Localizer.NoLocalization

    describe("and the source is a values map") {
      val summary = personBindingValidator.bindAndValidate(minor)

      it("should bind and validate the person") {
        summary shouldBe a[BoundAndValid[?]]
      }
    }

    describe("and the source is a JSON string") {
      val summaryFromJson =
        personBindingValidator.bindAndValidate("""{"firstName": "John", "lastName": "Smith", "age": 15}""")

      it("should bind and validate the person") {
        summaryFromJson shouldBe a[BoundAndValid[?]]
      }
    }
  }

  describe("when MyLocalizer is the given Localizer while binding") {
    given Localizer = MyLocalizer

    describe("and an ObjectBinder binds a source without the age") {
      val bindingResult = new ObjectBinder().bind[Person](missingAge, FieldKey.Root)

      it("should give the localized message") {
        bindingMessagesOf(bindingResult) shouldBe List("Field is required")
      }
    }

    describe("and a binding validator binds a source without the age") {
      val bindingAndValidation = personBindingValidator.bindAndValidate(missingAge)

      it("should give the localized message") {
        validationMessagesOf(bindingAndValidation) shouldBe List("Field is required")
      }
    }
  }

  describe("when a translating Localizer is given while binding") {
    given Localizer = FailureMessagesLocalizer

    describe("and an ObjectBinder binds a JSON string that does not parse") {
      val bindingResult = new ObjectBinder().bindJson[Person](badJson, FieldKey.Root)

      it("should give the localized message") {
        bindingMessagesOf(bindingResult) shouldBe List("The JSON is not valid")
      }
    }

    describe("and a binding validator binds a JSON string that does not parse") {
      val bindingAndValidation = personBindingValidator.bindAndValidate(badJson)

      it("should give the localized message") {
        validationMessagesOf(bindingAndValidation) shouldBe List("The JSON is not valid")
      }
    }

    describe("and the bound person fails a rule") {
      val bindingAndValidation = adultBindingValidator.bindAndValidate(minor)

      it("should give the localized message") {
        validationMessagesOf(bindingAndValidation) shouldBe List("Must be 18 or older")
      }
    }
  }

  describe("when Localizer.NoLocalization is the given Localizer while binding") {
    given Localizer = Localizer.NoLocalization

    describe("and an ObjectBinder binds a source without the age") {
      val bindingResult = new ObjectBinder().bind[Person](missingAge, FieldKey.Root)

      it("should keep the message key") {
        bindingMessagesOf(bindingResult) shouldBe List("required.field")
      }

      it("should translate it when localized afterwards") {
        bindingMessagesOf(bindingResult.localize(using FailureMessagesLocalizer)) shouldBe List("Field is required")
      }
    }

    describe("and a binding validator binds a source without the age") {
      val bindingAndValidation = personBindingValidator.bindAndValidate(missingAge)

      it("should translate it when localized afterwards") {
        validationMessagesOf(bindingAndValidation.localize(using FailureMessagesLocalizer)) shouldBe
          List("Field is required")
      }
    }

    describe("and an ObjectBinder binds a JSON string that does not parse") {
      val bindingResult = new ObjectBinder().bindJson[Person](badJson, FieldKey.Root)

      it("should translate it when localized afterwards") {
        bindingMessagesOf(bindingResult.localize(using FailureMessagesLocalizer)) shouldBe List("The JSON is not valid")
      }
    }

    describe("and the bound person fails a rule") {
      val bindingAndValidation = adultBindingValidator.bindAndValidate(minor)

      it("should translate it when localized afterwards") {
        validationMessagesOf(bindingAndValidation.localize(using FailureMessagesLocalizer)) shouldBe
          List("Must be 18 or older")
      }
    }
  }
}
