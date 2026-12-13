package tr.edu.sakarya.bil002.bdd;
import org.junit.platform.suite.api.*;
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key="cucumber.glue", value="tr.edu.sakarya.bil002.bdd")
@ConfigurationParameter(key="cucumber.plugin", value="pretty,html:target/bank-cucumber.html,json:target/bank-cucumber.json")
public class LiveCucumberTest { }
