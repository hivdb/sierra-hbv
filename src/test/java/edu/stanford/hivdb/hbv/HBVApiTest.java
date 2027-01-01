package edu.stanford.hivdb.hbv;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import edu.stanford.hivdb.graphql.ApiSnapshot;

/**
 * Guards what API clients see: the schema, and answers with every field.
 *
 * The expected files are in `src/test/resources/expected`. After an intended
 * change, run this test once with UPDATE_EXPECTED=1 and check the difference
 * before the commit.
 */
public class HBVApiTest {

	private static final ApiSnapshot snapshot = new ApiSnapshot(HBV.getInstance(), "", "StanfordHBV_0_1", "StanfordHBV_0_2");

	/** A reference sequence with some codons replaced: DRMs, an insertion, a stop codon, a mixture, a frame shift */
	private static String readSequence(String fileName) throws IOException {
		try (InputStream stream = HBVApiTest.class.getResourceAsStream("/apiSequences/" + fileName)) {
			return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replaceAll("\\s", "");
		}
	}

	private static Map<String, Object> reads(String gene, int position, Map<String, Integer> codons) {
		return Map.of(
			"gene", gene,
			"position", position,
			"totalReads", codons.values().stream().mapToInt(n -> n).sum(),
			"allCodonReads", codons.entrySet().stream().sorted(Map.Entry.comparingByKey())
				.map(codon -> Map.of("codon", codon.getKey(), "reads", codon.getValue())).toList());
	}

	/** The service does this when it starts, so it must not fail */
	@Test
	public void testPreload() {
		HBV.getInstance().preload();
	}

	@Test
	public void testSchema() throws IOException {
		snapshot.assertSchema("schema.graphqls");
	}

	@Test
	public void testAllFieldsOfSequence() throws IOException {
		snapshot.assertSequence("sequence-analysis.json", readSequence("hbv.txt"));
	}

	@Test
	public void testAllFieldsOfReads() throws IOException {
		snapshot.assertReads("sequence-reads-analysis.json", "HBV", List.of(
			reads("RT", 180, Map.of("ATG", 400, "CTG", 600)),
			reads("RT", 204, Map.of("ATG", 500, "GTG", 500)),
			reads("RT", 250, Map.of("ATG", 970, "TAG", 30))));
	}

	@Test
	public void testAllFieldsOfMutations() throws IOException {
		snapshot.assertMutations("mutations-analysis.json", List.of("RT:L180M", "RT:M204V"));
	}

	@Test
	public void testAllFieldsOfGene() throws IOException {
		snapshot.assertGene("gene.json", "RT");
	}

}
