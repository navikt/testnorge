package no.nav.testnav.dollyfasade.utility;

import lombok.experimental.UtilityClass;

@UtilityClass
public class TextUtility {

    public static final String BESTILLING_STATUS = """
            Returnerer bestillingId, som benyttes for å hente status/fremdrift fra angitt endepunkt.
            """;

    public static final String ASYK_BESKRIVELSE = """
            
            Oppretting skjer asynkront. Hent status og fremdrift med
            `GET /api/v1/dolly/bestilling/{bestillingId}`.
            """;


    public static final String ANDRE_OPPLYSNINGSTYPER = """
            
            Noen opplysningstyper krever at miljøer (environments [q1, q2 og/eller q4]) er satt, slike som
            aareg, arenaforvalter, dokarkiv, pensjonsforvalter, inntektsmelding, instdata, instdataKdi.
            """;

    public static final String MILJOE_OPPLYSNINGER = """
            Liste med miljoer ([q1, q2, q4]); når utelatt hentes miljøer fra opprinnelig bestilling.
            """;
}
