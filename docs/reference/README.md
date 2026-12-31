# Local API References

Run `./setup.sh` to fetch the official PaperMC documentation source into `papermc-docs/` and matching Paper API Javadocs into `paper-javadocs/`. Both folders are ignored by Git because they are downloaded/generated references. The local `paper-docs` MCP server searches and reads them.

If Paper API version changes, rerun `./gradlew downloadPaperJavadocs` and verify `paper_reference_status`.
