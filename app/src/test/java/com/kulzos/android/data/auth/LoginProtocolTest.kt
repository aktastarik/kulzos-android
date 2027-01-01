package com.kulzos.android.data.auth

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LoginProtocolTest {
    @Test
    fun loginRequest_usesSiteFormFieldsAndOptionalCsrf() {
        val spec = LoginProtocol.buildLoginRequest("mavi defter", "secret", remember = true, csrfToken = "abc")
        assertThat(spec.method).isEqualTo("POST")
        assertThat(spec.url).isEqualTo("https://kulzos.com/inc/reglogin.php")
        assertThat(spec.form["islem"]).isEqualTo("giris")
        assertThat(spec.form["nick"]).isEqualTo("mavi defter")
        assertThat(spec.form["sifre"]).isEqualTo("secret")
        assertThat(spec.form["aciktut"]).isEqualTo("1")
        assertThat(spec.csrfHeader).isEqualTo("abc")
        val without = LoginProtocol.buildLoginRequest("nick", "x", remember = false, csrfToken = "")
        assertThat(without.form["aciktut"]).isEqualTo("0")
        assertThat(without.csrfHeader).isNull()
    }

    @Test
    fun loginResponse_readsSuccessAndFailureFixtures() {
        assertThat(LoginProtocol.parseLoginResponse(fixture("login-success.json"))).isEqualTo(LoginResult.Success)
        val failure = LoginProtocol.parseLoginResponse(fixture("login-failure.json"))
        assertThat(failure).isInstanceOf(LoginResult.Failure::class.java)
        assertThat((failure as LoginResult.Failure).message).contains("hatalı")
    }

    @Test
    fun cookies_roundTripAndParseSetCookie() {
        val parsed = CookieCodec.fromSetCookie("PHPSESSID=xyz; Path=/; Secure; HttpOnly")
        assertThat(parsed).isNotNull()
        assertThat(parsed!!.name).isEqualTo("PHPSESSID")
        assertThat(parsed.httpOnly).isTrue()
        val encoded = CookieCodec.encode(listOf(parsed))
        val decoded = CookieCodec.decode(encoded)
        assertThat(decoded).hasSize(1)
        assertThat(decoded.first().value).isEqualTo("xyz")
        assertThat(decoded.first().secure).isTrue()
    }

    @Test
    fun sessionNick_isReadFromHomepageScript() {
        assertThat(LoginProtocol.parseSessionNick("""var sessionNick = "mavi defter";""")).isEqualTo("mavi defter")
        assertThat(LoginProtocol.parseSessionNick("""var sessionNick = "";""")).isNull()
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("fixtures/$name")).bufferedReader().readText()
}
