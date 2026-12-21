package org.mifos.integrationtest.common;

import static com.google.common.truth.Truth.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BatchCsvFilesTest {

    private static final String HEADER = "id,request_id,payment_mode,payer_identifier_type,payer_identifier,payee_identifier_type,"
            + "payee_identifier,amount,currency,note";

    @TempDir
    Path dir;

    private Path original(String body) throws IOException {
        Path file = dir.resolve("batch.csv");
        Files.writeString(file, body);
        return file;
    }

    @Test
    void theCopyNamesThePayerInEveryRowThatHadOne() throws IOException {
        Path original = original(HEADER + "\n0,r0,mojaloop,accountNumber,111,msisdn,555,10,USD,a\n1,r1,mojaloop,,,msisdn,556,10,USD,b");

        Path copy = BatchCsvFiles.copy(original, dir.resolve("copies"), "0413356886", "MSISDN", false, () -> "unused");

        assertThat(Files.readString(copy))
                .isEqualTo(HEADER + "\n0,r0,mojaloop,MSISDN,0413356886,msisdn,555,10,USD,a\n1,r1,mojaloop,,,msisdn,556,10,USD,b");
    }

    @Test
    void freshIdsReplaceTheGeneratedRequestIdsAndKeepNamedOnes() throws IOException {
        String generated = "f1e22fe3-9740-4fba-97b6-78f43bfa7f2f";
        Path original = original(HEADER + "\n0," + generated + ",mojaloop,msisdn,1,msisdn,555,10,USD,a\n1," + generated
                + ",mojaloop,msisdn,1,msisdn,556,10,USD,b\n2,pv-bad-amount,mojaloop,msisdn,1,msisdn,557,-5,USD,c"
                + "\n3,,mojaloop,msisdn,1,msisdn,558,10,USD,d");
        Iterator<String> ids = List.of("n1", "n2").iterator();

        Path copy = BatchCsvFiles.copy(original, dir.resolve("copies"), null, "MSISDN", true, ids::next);

        assertThat(Files.readString(copy)).isEqualTo(HEADER + "\n0,n1,mojaloop,msisdn,1,msisdn,555,10,USD,a"
                + "\n1,n2,mojaloop,msisdn,1,msisdn,556,10,USD,b\n2,pv-bad-amount,mojaloop,msisdn,1,msisdn,557,-5,USD,c"
                + "\n3,,mojaloop,msisdn,1,msisdn,558,10,USD,d");
    }

    @Test
    void aFileWithoutTheColumnsIsSentAsItIs() throws IOException {
        Path original = original("id,paymentmode\n0,mojaloop\n");

        assertThat(BatchCsvFiles.copy(original, dir.resolve("copies"), "0413356886", "MSISDN", true, () -> "x")).isEqualTo(original);
    }

    @Test
    void windowsLineEndingsAreKept() throws IOException {
        Path original = original("payer_identifier_type,payer_identifier\r\naccountNumber,111\r\n");

        Path copy = BatchCsvFiles.copy(original, dir.resolve("copies"), "0413356886", "MSISDN", false, () -> "unused");

        assertThat(Files.readString(copy)).isEqualTo("payer_identifier_type,payer_identifier\r\nMSISDN,0413356886\r\n");
    }

    /** BD-012 sends a raw body, with no file: path(null, ...) threw from the map lookup. */
    @Test
    void aScenarioWithoutAFileGetsTheOriginalPath() {
        assertThat(BatchCsvFiles.path(null, "resources/null")).isEqualTo("resources/null");
    }
}
