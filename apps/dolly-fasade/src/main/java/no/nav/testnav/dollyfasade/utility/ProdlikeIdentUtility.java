package no.nav.testnav.dollyfasade.utility;

import lombok.experimental.UtilityClass;

import java.util.Objects;

import static java.util.Objects.nonNull;

@UtilityClass
public class ProdlikeIdentUtility {

    public static boolean isProdlikeIdent(String ident) {

        return (nonNull(ident) &&
                ident.length() == 11) &&
               (Objects.equals(ident.charAt(2), '0') ||
                Objects.equals(ident.charAt(2), '1') ||
                Objects.equals(ident.charAt(2), '2') ||
                Objects.equals(ident.charAt(3), '3'));
    }
}
