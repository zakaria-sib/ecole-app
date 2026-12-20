package ma.emsi.ecole.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsrfUtilTest {

    @Test
    void estValide_comparaison() {
        assertTrue(CsrfUtil.estValide("abc123", "abc123"));
        assertFalse(CsrfUtil.estValide("abc123", "abc124"));
        assertFalse(CsrfUtil.estValide("abc123", null));     // paramètre absent du formulaire
        assertFalse(CsrfUtil.estValide(null, "abc123"));     // pas de jeton en session
        assertFalse(CsrfUtil.estValide("abc123", ""));
    }
}
