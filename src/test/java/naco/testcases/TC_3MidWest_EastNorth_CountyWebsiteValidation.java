package naco.testcases;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import naco.datadriven.DataBaseReader;
import naco.pageobject.Page2CountyExpolorerPage;
import naco.reusablecomponent.BaseTest;
import naco.testcases.validation.CountyWebsiteCheck;

public class TC_3MidWest_EastNorth_CountyWebsiteValidation extends BaseTest {
	Page2CountyExpolorerPage p2;

	@DataProvider(name = "MidWestCountyFipsData", parallel = true)
	public Object[][] countyFipsProvider() throws SQLException {

		p2 = p1.GoToCountyExplorer();
		p2.toggleclick();
		// 'IL', 'IN', 'MI', 'OH', 'WI'
		String EastNorthQuery = "SELECT StateCode FROM USA WHERE StateCode IN ('WI','OH')";
		List<String> states = DataBaseReader.getDatafromDB(EastNorthQuery);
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

	@Test(dataProvider = "MidWestCountyFipsData")
	public void validateCounty(String statecode, String countyName, String fips) {
		// NACO API -> found -> website -> website status; fails with a labelled message
		new CountyWebsiteCheck().verify(countyName, fips);
	}
}
