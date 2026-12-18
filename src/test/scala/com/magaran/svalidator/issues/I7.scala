package com.magaran.svalidator.issues

import com.magaran.nonempty.NonEmptySet
import com.magaran.nonempty.NonEmptyVec
import com.magaran.svalidator.testing.extensions.validation.withoutdata.shouldBeValid
import com.magaran.svalidator.testing.extensions.validation.withoutdata.shouldHaveValidationErrorFor
import com.magaran.svalidator.validation.simple.SimpleValidator
import com.magaran.svalidator.validation.ResultWithoutData
import testUtils.Observes

/** Regression for [[https://github.com/magaransoft/svalidator/issues/7 issue #7]]: list rules take the non-empty
  * collections of non-empty, `NonEmptyVec` and `NonEmptySet`, through their common parent `NonEmptyIterableOnce`.
  * Before 0.3.0 neither rule compiled, since the selectors had to return a `Seq`.
  */
class I7 extends Observes {

  case class Instance(values: NonEmptyVec[Int], tags: NonEmptySet[String])

  class InstanceValidator extends SimpleValidator[Instance] {
    def validate(using Instance): ResultWithoutData = WithRules(
      ForEach { _.values } must { _ > 0 } withMessage "positive",
      ForEach { _.tags } must { _.nonEmpty } withMessage "required"
    )
  }

  describe("when validating an instance whose list properties are non-empty collections") {
    val sut = new InstanceValidator

    describe("and every element passes its rule") {
      val result = sut.validate(using Instance(NonEmptyVec(1, 2), NonEmptySet("a", "b")))

      it("should be valid") {
        result.shouldBeValid()
      }
    }

    describe("and an element of each collection fails its rule") {
      val result = sut.validate(using Instance(NonEmptyVec(1, -2), NonEmptySet("")))

      it("should report each failure under its element's index") {
        result shouldHaveValidationErrorFor "values[1]" withMessageKey "positive"
        result shouldHaveValidationErrorFor "tags[0]" withMessageKey "required"
      }
    }
  }
}
