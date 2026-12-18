package integration.com.magaran.svalidator.binding

import com.magaran.svalidator.binding.*
import com.magaran.svalidator.binding.binders.special.ObjectBinder
import com.magaran.svalidator.binding.binders.TypedBinder
import com.magaran.svalidator.binding.config.BindingConfig
import com.magaran.svalidator.validation.Localizer
import com.magaran.svalidator.FieldKey
import testUtils.Observes

case class TaggedForm(tags: List[String]) derives TypedBinder

/** What the wiki's binding page promises of a `new ObjectBinder()` built outside the library: this package is not
  * `com.magaran.svalidator`, so it reaches only the public constructor (Jhin, PR #12, finding 1).
  */
class ObjectBinderInstanceSpecs extends Observes {

  given BindingConfig  = BindingConfig.default
  given BindingContext = BindingContext.empty
  given Localizer      = Localizer.NoLocalization

  val sut = new ObjectBinder()

  describe("when binding a values map whose list index is written with a dot") {
    val result = sut.bind[TaggedForm](ValuesMap(Map("tags.0" -> Seq("demo"))), FieldKey.Root)

    it("should normalize the key and bind the list") {
      result match {
        case BindingPass(value)      => value shouldBe TaggedForm(List("demo"))
        case failure: BindingFailure => fail(s"Expected a pass, got $failure")
      }
    }
  }

  describe("when binding a string that is not valid JSON") {
    val result = sut.bindJson[TaggedForm]("{not json", FieldKey.Root)

    it("should give a binding failure under invalid.json") {
      result match {
        case failure: BindingFailure => failure.fieldErrors.map(_.messageParts.messageKey) shouldBe List("invalid.json")
        case BindingPass(value)      => fail(s"Expected a failure, got $value")
      }
    }
  }
}
