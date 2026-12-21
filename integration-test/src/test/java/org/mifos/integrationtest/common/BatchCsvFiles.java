package org.mifos.integrationtest.common;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The batch file a scenario sends, when the deployment under test needs it changed. Without either setting, the demo
 * files are sent as they are.
 *
 * <ul>
 * <li>{@code BATCH_PAYER_IDENTIFIER} (and {@code BATCH_PAYER_IDENTIFIER_TYPE}, default {@code MSISDN}): the payer every
 * row with a payer names. The demo files name payers that exist only where mock-payment-schema authorizes every batch;
 * a real payer bank (connector-ams-mifosx, PHEE-493) declines them. Rows with no payer keep none: a scenario may test
 * how the payer is resolved.</li>
 * <li>{@code BATCH_FRESH_REQUEST_IDS=true}: every row whose request ID is a generated one (UUID-shaped, 36 characters)
 * gets a new one. connector-channel answers a repeated request ID with the first answer (idempotency), so a file sent a
 * second time starts no payments; some demo files also repeat IDs inside the file. A named ID ({@code pv-bad-amount})
 * is what its scenario looks for, so it is kept.</li>
 * </ul>
 *
 * <p>
 * "I have the demo csv file" prepares the copy once per scenario, so every later step of the scenario reads the file
 * that was sent.
 */
public final class BatchCsvFiles {

    static final String PAYER_ENV = "BATCH_PAYER_IDENTIFIER";
    static final String PAYER_TYPE_ENV = "BATCH_PAYER_IDENTIFIER_TYPE";
    static final String FRESH_IDS_ENV = "BATCH_FRESH_REQUEST_IDS";
    private static final Path COPIES = Path.of("build", "batch_demo_csv_sent");
    private static final Map<String, Path> PREPARED = new ConcurrentHashMap<>();
    /** A UUID's length: the demo files' generated IDs have it (some aren't valid UUIDs), named IDs don't. */
    private static final int GENERATED_ID_LENGTH = 36;

    private BatchCsvFiles() {}

    /** Prepares the copy of {@code fileName} (found at {@code original}) that this scenario sends, if one is needed. */
    public static void prepare(String fileName, String original) {
        String payer = System.getenv(PAYER_ENV);
        boolean freshIds = Boolean.parseBoolean(System.getenv(FRESH_IDS_ENV));
        if ((payer == null || payer.isBlank()) && !freshIds) {
            PREPARED.remove(fileName);
            return;
        }
        String type = System.getenv(PAYER_TYPE_ENV);
        Path copy = copy(Path.of(original), COPIES, payer == null || payer.isBlank() ? null : payer.trim(),
                type == null || type.isBlank() ? "MSISDN" : type.trim(), freshIds, () -> UUID.randomUUID().toString());
        PREPARED.put(fileName, copy);
    }

    /**
     * The file to read or send for {@code fileName}: the prepared copy, or {@code original}. A scenario that sends a
     * raw body has no file name.
     */
    public static String path(String fileName, String original) {
        Path copy = fileName == null ? null : PREPARED.get(fileName);
        return copy == null ? original : copy.toString();
    }

    /**
     * Writes the copy under {@code dir} (same file name) and returns it. A file without the columns to change is
     * returned as it is.
     */
    static Path copy(Path original, Path dir, String payer, String payerType, boolean freshIds, Supplier<String> ids) {
        try {
            String text = Files.readString(original, StandardCharsets.UTF_8);
            String newline = text.contains("\r\n") ? "\r\n" : "\n";
            List<String> lines = Arrays.asList(text.split("\r?\n", -1));
            List<String> header = Arrays.asList(lines.get(0).split(",", -1));
            int typeColumn = payer == null ? -1 : header.indexOf("payer_identifier_type");
            int payerColumn = payer == null ? -1 : header.indexOf("payer_identifier");
            int idColumn = freshIds ? header.indexOf("request_id") : -1;
            boolean changePayer = typeColumn >= 0 && payerColumn >= 0;
            if (!changePayer && idColumn < 0) {
                return original;
            }
            List<String> out = new ArrayList<>(lines.size());
            out.add(lines.get(0));
            for (String line : lines.subList(1, lines.size())) {
                String[] cells = line.split(",", -1);
                if (changePayer && cells.length > Math.max(typeColumn, payerColumn) && !cells[payerColumn].isBlank()) {
                    cells[typeColumn] = payerType;
                    cells[payerColumn] = payer;
                }
                if (idColumn >= 0 && cells.length > idColumn && cells[idColumn].length() == GENERATED_ID_LENGTH) {
                    cells[idColumn] = ids.get();
                }
                out.add(String.join(",", cells));
            }
            Files.createDirectories(dir);
            Path copy = dir.resolve(original.getFileName());
            Files.writeString(copy, String.join(newline, out), StandardCharsets.UTF_8);
            return copy;
        } catch (IOException e) {
            throw new UncheckedIOException("Can't write the copy of " + original + " to send", e);
        }
    }
}
