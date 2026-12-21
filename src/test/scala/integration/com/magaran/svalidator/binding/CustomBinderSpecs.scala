package integration.com.magaran.svalidator.binding

import com.magaran.svalidator.binding.*
import com.magaran.svalidator.binding.binders.special.ObjectBinder
import com.magaran.svalidator.binding.binders.TypedBinder
import com.magaran.svalidator.binding.config.BindingConfig
import com.magaran.svalidator.validation.Localizer
import com.magaran.svalidator.FieldKey
import com.magaran.svalidator.NestedFieldKey
import testUtils.Observes

// The wiki's custom binder sample, verbatim, with the sample's own imports above.

final case class ZipCode(value: String)

given TypedBinder[ZipCode] with
  override def bind(source: Source, fieldKey: FieldKey)(using BindingConfig, BindingContext): BindingResult[ZipCode] =
    given Source = source
    source match
      case map: ValuesMap =>
        fieldKey match
          case nested: NestedFieldKey =>
            map.get(nested) match
              case Some(values) if values.headOption.exists(_.trim.nonEmpty) =>
                BindingPass(ZipCode(values.head.trim))
              case Some(_) =>
                BindingFailure(fieldKey, "invalid.zipcode", None)
              case None =>
                BindingFailure(fieldKey, "required.field", Some(new NoSuchElementException()))
          case FieldKey.Root =>
            BindingFailure(fieldKey, "invalid.root.binding", None)
      case _ =>
        BindingFailure(fieldKey, "invalid.source", None)

case class ShippingForm(zip: ZipCode, backupZip: Option[ZipCode]) derives TypedBinder

/** What the wiki's custom binders page promises of its `ZipCode` binder: the sample compiles outside the library's
  * package, it binds and fails as written, and its `NoSuchElementException` cause lets `Option[ZipCode]` bind a
  * missing value as `None` (Jhin, PR #12, finding 3).
  */
class CustomBinderSpecs extends Observes {

  given BindingConfig  = BindingConfig.default
  given BindingContext = BindingContext.empty
  given Localizer      = Localizer.NoLocalization

  val sut = new ObjectBinder()

  private def errorKeysOf(result: BindingResult[ShippingForm]): List[(String, String)] = {
    result match {
      case failure: BindingFailure =>
        failure.fieldErrors.map(error => (error.fieldKey.toString, error.messageParts.messageKey))
      case BindingPass(value) => fail(s"Expected a failure, got $value")
    }
  }

  describe("when binding a form through the wiki's ZipCode binder") {

    describe("and the zip code has a value") {
      val result = sut.bind[ShippingForm](ValuesMap(Map("zip" -> Seq(" 10001 "))), FieldKey.Root)

      it("should bind the trimmed value, and the missing optional zip code as None") {
        result match {
          case BindingPass(value)      => value shouldBe ShippingForm(ZipCode("10001"), None)
          case failure: BindingFailure => fail(s"Expected a pass, got $failure")
        }
      }
    }

    describe("and the zip code is blank") {
      val result = sut.bind[ShippingForm](ValuesMap(Map("zip" -> Seq("  "))), FieldKey.Root)

      it("should fail under invalid.zipcode") {
        errorKeysOf(result) shouldBe List(("zip", "invalid.zipcode"))
      }
    }

    describe("and the zip code is missing") {
      val result = sut.bind[ShippingForm](ValuesMap(Map.empty), FieldKey.Root)

      it("should fail under required.field") {
        errorKeysOf(result) shouldBe List(("zip", "required.field"))
      }
    }
  }

  describe("when the wiki's ZipCode binder binds a missing value on its own") {
    val result = summon[TypedBinder[ZipCode]].bind(ValuesMap(Map.empty), NestedFieldKey("zip"))

    it("should give a NoSuchElementException as the cause") {
      result match {
        case failure: BindingFailure => failure.cause.map(_.getClass) shouldBe Some(classOf[NoSuchElementException])
        case BindingPass(value)      => fail(s"Expected a failure, got $value")
      }
    }
  }
}
