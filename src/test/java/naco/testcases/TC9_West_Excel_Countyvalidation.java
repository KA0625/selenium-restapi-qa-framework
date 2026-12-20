package naco.testcases;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;


import org.testng.ITestContext;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import naco.datadriven.ExcelReader;
import naco.pageobject.Page2CountyExpolorerPage;

import naco.testcases.validation.CountyWebsiteCheck;
import naco.reusablecomponent.BaseTest;
public class TC9_West_Excel_Countyvalidation extends BaseTest {

	Page2CountyExpolorerPage p2;
	
	
	@DataProvider(name = "NorthEastCountyFipsData", parallel = true)
	public Object[][] countyFipsProvider(ITestContext context)  {
		
		p2 = p1.GoToCountyExplorer();
		p2.toggleclick(); 
		ExcelReader reader = new ExcelReader();
		List<String> states = reader.getDatafromExceltc9();
		
		    List<Object[]> allCountyRows = new ArrayList<>();
		    for (String stateCode : states) {
		p2.selectstate(stateCode);

		Map<String, String> fipsMap = p2.getcountyfips(stateCode);


		
		for (Map.Entry<String, String> entry : fipsMap.entrySet()) {
			allCountyRows.add(new Object[]{
	                stateCode,
	                entry.getKey(),     // county name
	                entry.getValue()    // fips
	            });
			
		}
		    }
		return allCountyRows.toArray(new Object[0][]);
		    
	}

	@Test(dataProvider = "NorthEastCountyFipsData")
	public void validateCounty(String statecode, String countyName, String fips) {
		
		new CountyWebsiteCheck().verify(countyName, fips);
	}
	   
	}


