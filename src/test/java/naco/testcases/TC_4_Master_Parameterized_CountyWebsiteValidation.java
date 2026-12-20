package naco.testcases;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.testng.ITestContext;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Parameters;
import org.testng.annotations.Test;

import naco.datadriven.DataBaseReader;
import naco.pageobject.Page2CountyExpolorerPage;
import naco.reusablecomponent.BaseTest;
import naco.testcases.validation.CountyWebsiteCheck;

public class TC_4_Master_Parameterized_CountyWebsiteValidation extends BaseTest {

	Page2CountyExpolorerPage p2;

	// have to trial two data providers

	@DataProvider(name = "NorthEastCountyFipsData", parallel = true)
	public Object[][] countyFipsProvider(ITestContext context) throws SQLException {
		String stateList = context.getCurrentXmlTest().getParameter("stateList");
		p2 = p1.GoToCountyExplorer();
		p2.toggleclick();
		// String stateList = "'DE','MD','VA'";
		List<String> states = DataBaseReader
				.getDatafromDB("SELECT StateCode FROM USA WHERE StateCode IN (" + stateList + ")");

		List<Object[]> allCountyRows = new ArrayList<>();
		for (String stateCode : states) {
			p2.selectstate(stateCode);

			Map<String, String> fipsMap = p2.getcountyfips(stateCode);

			for (Map.Entry<String, String> entry : fipsMap.entrySet()) {
				allCountyRows.add(new Object[] { stateCode, entry.getKey(), // county name
						entry.getValue() // fips
				});

			}
		}
		return allCountyRows.toArray(new Object[0][]);

	}

	@Parameters("stateList")
	@Test(dataProvider = "NorthEastCountyFipsData")
	public void validateCounty(String statecode, String countyName, String fips) {
		// NACO API -> found -> website -> website status; fails with a labelled message
		new CountyWebsiteCheck().verify(countyName, fips);
	}

}
