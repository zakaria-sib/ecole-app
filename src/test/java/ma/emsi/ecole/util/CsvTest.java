package ma.emsi.ecole.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvTest {

    @ParameterizedTest(name = "cellule commençant par {0} -> préfixée d'une apostrophe")
    @ValueSource(strings = {"=1+1", "+33 6 00", "-2+3", "@SUM(A1:A2)", "\tcache", "\r=1+1"})
    @DisplayName("Injection de formule : tout début dangereux est neutralisé")
    void injection_neutralisee(String dangereuse) {
        String cellule = Csv.texte(dangereuse);
        // Entre guillemets si la valeur contient \r ; dans tous les cas le 1er caractère lu par Excel est '
        String contenu = cellule.startsWith("\"") ? cellule.substring(1) : cellule;
        assertTrue(contenu.startsWith("'" + dangereuse.charAt(0)), cellule);
    }

    @Test
    @DisplayName("=HYPERLINK(...) : neutralisé ET correctement mis entre guillemets")
    void hyperlink() {
        assertEquals("\"'=HYPERLINK(\"\"http://pirate.example\"\";\"\"Cliquez\"\")\"",
                Csv.texte("=HYPERLINK(\"http://pirate.example\";\"Cliquez\")"));
    }

    @Test
    void texteOrdinaire_inchange() {
        assertEquals("Élodie Benani", Csv.texte("Élodie Benani"));
        assertEquals("", Csv.texte(null));
        assertEquals("", Csv.texte(""));
        assertEquals("a=b", Csv.texte("a=b"));           // '=' au milieu : sans danger
    }

    @Test
    @DisplayName("Séparateur, guillemet et saut de ligne -> valeur entre guillemets, \" doublés")
    void guillemets() {
        assertEquals("\"Retard; bus\"", Csv.texte("Retard; bus"));
        assertEquals("\"Il a dit \"\"malade\"\"\"", Csv.texte("Il a dit \"malade\""));
        assertEquals("\"ligne 1\nligne 2\"", Csv.texte("ligne 1\nligne 2"));
    }

    @Test
    @DisplayName("Nombres : virgule décimale, 2 décimales, vide si absent")
    void nombres() {
        assertEquals("12,50", Csv.nombre(12.5));
        assertEquals("15,20", Csv.nombre(15.2));
        assertEquals("0,00", Csv.nombre(0.0));
        assertEquals("", Csv.nombre(null));
    }

    @Test
    void ligne_separateurPointVirguleEtCrlf() {
        assertEquals("a;;12,50\r\n", Csv.ligne("a", "", Csv.nombre(12.5)));
    }
}
