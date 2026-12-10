import KmpyHttpcore2
import Testing

@Test
func kmpyHttpcore2ExportsCoreTypes() {
    #expect(!KmpyHttpcore2.version.isEmpty)
    #expect(KmpyHttpcore2.DEFAULT_PORTS["https"] == 443)
    #expect(KmpyHttpcore2.DEFAULT_PORTS["http"] == 80)
    #expect(!KmpyHttpcore2.currentAsyncLibrary().isEmpty)
}
