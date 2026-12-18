package integration.com.magaran.svalidator.validation.simple

import com.magaran.nonempty.NonEmptySet
import com.magaran.nonempty.NonEmptyVec
import com.magaran.svalidator.validation.*
import com.magaran.svalidator.validation.functional.FunctionalValidator
import com.magaran.svalidator.validation.simple.SimpleValidator
import testUtils.Observes

case class Basket(
  quantities: NonEmptyVec[Int],
  labels: NonEmptySet[String],
  addresses: NonEmptyVec[Address],
  backupAddresses: NonEmptySet[Address]
)

case class Readings(numbers: Vector[Int], maybeNumber: Option[Int])

case class Submission(code: String, digits: Array[Int], addresses: Array[Address])

/** The `Rule` forms over a `String` and an `Array`, which need `.toSeq` since the non-empty overloads. */
class SubmissionValidator extends SimpleValidator[Submission] {
  def validate(using Submission): ResultWithoutData = WithRules(
    RuleForEach { submission => submission.code.toSeq } ForField "code"
      must { _.isDigit } withMessage "Must be a digit",
    RuleForEach { submission => submission.digits.toSeq } ForField "digits"
      must { _ > 0 } withMessage "Must be a positive number",
    RuleForEachComponent { submission => submission.addresses.toSeq } ForField "addresses"
      validateUsing AddressValidator()
  )
}

/** The macro forms: `ForEach` and `ForEachComponent`. */
class BasketValidator extends SimpleValidator[Basket] {
  def validate(using Basket): ResultWithoutData = WithRules(
    ForEach { _.quantities } must { _ > 0 } withMessage "Must be a positive number",
    ForEach { _.labels } mustNot { _.isEmpty } withMessage "Must not be empty",
    ForEachComponent { _.addresses } validateUsing AddressValidator(),
    ForEachComponent { _.backupAddresses } validateUsing AddressValidator()
  )
}

/** The arbitrary-expression forms: `RuleForEach` and `RuleForEachComponent`, named with `ForField`. */
class BasketRuleFormValidator extends SimpleValidator[Basket] {
  def validate(using Basket): ResultWithoutData = WithRules(
    RuleForEach { basket => basket.quantities } ForField "quantities"
      must { _ > 0 } withMessage "Must be a positive number",
    RuleForEach { basket => basket.labels } ForField "labels"
      mustNot { _.isEmpty } withMessage "Must not be empty",
    RuleForEachComponent { basket => basket.addresses } ForField "addresses"
      validateUsing AddressValidator(),
    RuleForEachComponent { basket => basket.backupAddresses } ForField "backupAddresses"
      validateUsing AddressValidator()
  )
}

/** The macro forms again, in a functional validator. */
class FunctionalBasketValidator extends FunctionalValidator[Basket, Unit, Unit, Unit] {
  override def validate(instance: Basket, inputData: Unit)(using Unit): Either[Invalid, Unit] = {
    WhenValidating(instance)
      .withSuccessData(())
      .withRules(
        ForEach { _.quantities } must { _ > 0 } withMessage "Must be a positive number",
        ForEach { _.labels } mustNot { _.isEmpty } withMessage "Must not be empty",
        ForEachComponent { _.addresses } validateUsing AddressValidator(),
        ForEachComponent { _.backupAddresses } validateUsing AddressValidator()
      )
  }
}

class NonEmptyListRuleIntegrationSpecs extends Observes {

  val validAddress: Address   = Address("line1", "line2", "city", "state", "someZip")
  val invalidAddress: Address = Address("line1", "line2", "city", "state", "aZipThatIsTooLong")

  val basket: Basket = Basket(
    quantities = NonEmptyVec(3, 1, 4),
    labels = NonEmptySet("fragile", "heavy"),
    addresses = NonEmptyVec(validAddress, validAddress.copy(city = "anotherCity")),
    backupAddresses = NonEmptySet(validAddress)
  )

  def failedKeys(result: ResultWithoutData): Set[String] = result match {
    case Valid             => Set.empty
    case Invalid(failures) => failures.map(_.fieldKey.toString).toSet
  }

  /* The functional variant is wrapped in a regular validator, so every variant is tested the same way. */
  val functionalSut: Validator[Basket, ResultWithoutData] = instance ?=> {
    val context: Unit = ()
    FunctionalBasketValidator().validate(instance, ())(using context) match {
      case Left(invalidResult) => invalidResult
      case Right(_)            => Valid
    }
  }

  Vector(
    "BasketValidator"           -> BasketValidator(),
    "BasketRuleFormValidator"   -> BasketRuleFormValidator(),
    "FunctionalBasketValidator" -> functionalSut
  ).foreach { (sutName, sut) =>
    describe(s"when validating a basket of non-empty collections using the $sutName") {

      describe("and every element passes its rule") {
        val result = sut.validate(using basket)

        it("should be valid") {
          failedKeys(result) shouldBe Set.empty
        }
      }

      describe("and some quantities of a NonEmptyVec are not positive") {
        val result = sut.validate(using basket.copy(quantities = NonEmptyVec(3, -1, 4, -5)))

        it("should report exactly those quantities, under their positions") {
          failedKeys(result) shouldBe Set("quantities[1]", "quantities[3]")
        }
      }

      describe("and a label of a NonEmptySet is empty") {
        val labels: NonEmptySet[String] = NonEmptySet("fragile", "", "heavy")
        val result                      = sut.validate(using basket.copy(labels = labels))

        it("should report it under its position in the set's iteration order") {
          failedKeys(result) shouldBe Set(s"labels[${labels.iterator.indexWhere(_.isEmpty)}]")
        }
      }

      describe("and an address of a NonEmptyVec has a zip longer than 10 characters") {
        val result = sut.validate(using basket.copy(addresses = NonEmptyVec(validAddress, invalidAddress)))

        it("should report the zip under the address's position") {
          failedKeys(result) shouldBe Set("addresses[1].zip")
        }
      }

      describe("and an address of a NonEmptySet has a zip longer than 10 characters") {
        val backupAddresses: NonEmptySet[Address] = NonEmptySet(validAddress, invalidAddress)
        val result                                = sut.validate(using basket.copy(backupAddresses = backupAddresses))

        it("should report the zip under the address's position in the set's iteration order") {
          val position = backupAddresses.iterator.indexWhere(_.zip.length > 10)
          failedKeys(result) shouldBe Set(s"backupAddresses[$position].zip")
        }
      }
    }
  }

  describe("when compiling a list rule over a property that is neither a Seq nor a non-empty collection") {

    it("should refuse an Option, which is ForOptional's job") {
      """new SimpleValidator[Readings] {
           def validate(using Readings): ResultWithoutData = WithRules(
             ForEach { _.maybeNumber } must { _ > 0 } withMessage "Must be a positive number"
           )
         }""" shouldNot typeCheck
    }

    it("should still accept a Vector, through the Seq form") {
      """new SimpleValidator[Readings] {
           def validate(using Readings): ResultWithoutData = WithRules(
             ForEach { _.numbers } must { _ > 0 } withMessage "Must be a positive number"
           )
         }""" should compile
    }
  }

  /* Jhin, PR #8, finding 1: with one `RuleForEach`, Scala converted a `String` or an `Array` to the `Seq` it expected.
   * With two overloads it types the expression first and finds no overload for it, so these need `.toSeq` now. */
  describe("when a Rule form's expression gives a String or an Array") {

    describe("and the expression converts it with toSeq") {
      val submission = Submission("3x5", Array(1, -2), Array(validAddress, invalidAddress))
      val result     = SubmissionValidator().validate(using submission)

      it("should report each failure under its element's index") {
        failedKeys(result) shouldBe Set("code[1]", "digits[1]", "addresses[1].zip")
      }
    }

    describe("and the expression gives it as it is") {

      it("should not compile for a String in RuleForEach") {
        """new SimpleValidator[Submission] {
             def validate(using Submission): ResultWithoutData = WithRules(
               RuleForEach { submission => submission.code } ForField "code"
                 must { _.isDigit } withMessage "Must be a digit"
             )
           }""" shouldNot typeCheck
      }

      it("should not compile for an Array in RuleForEach") {
        """new SimpleValidator[Submission] {
             def validate(using Submission): ResultWithoutData = WithRules(
               RuleForEach { submission => submission.digits } ForField "digits"
                 must { _ > 0 } withMessage "Must be a positive number"
             )
           }""" shouldNot typeCheck
      }

      it("should not compile for an Array in RuleForEachComponent") {
        """new SimpleValidator[Submission] {
             def validate(using Submission): ResultWithoutData = WithRules(
               RuleForEachComponent { submission => submission.addresses } ForField "addresses"
                 validateUsing AddressValidator()
             )
           }""" shouldNot typeCheck
      }
    }
  }
}
