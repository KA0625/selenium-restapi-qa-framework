package naco.pageobject;



import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;

import naco.reusablecomponent.AbstractComponents;


public class Page1WelcomePage extends AbstractComponents{
	/** The NACO page sometimes stays on its loading picture; without it the whole state is lost. */
	private static final int MAX_ATTEMPTS = 3;

	WebDriver driver;
	public Page1WelcomePage(WebDriver driver) {
		super(driver);
	this.driver=driver;
	PageFactory.initElements(driver, this);
	}
	
	@FindBy(xpath="//*[text()='County Economies 2025']")
	WebElement CountyEconomies;
	@FindBy (xpath="//*[text()='Find county data']")
	WebElement CountyData;
	@FindBy(xpath="//*[text()='Advocacy profiles']")
    WebElement profiles;
	////*[@id='welcome-screen']/div[3]
	/// ////*[text()='find a county']
	// Handles uppercase/lowercase variations across Linux/Windows Chrome engines
	@FindBy(xpath = "//div[@class='ce-button']//div[contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'find a county')]")
	WebElement County;
  
    @FindBy(xpath="//*[text()='Keep me updated']")
    WebElement Update;

	

	
	public Page2CountyExpolorerPage GoToCountyExplorer() {
		
		for (int attempt = 1; ; attempt++) {
			try {
				waitforWebElementVisible(County);
				break;
			} catch (TimeoutException e) {
				if (attempt == MAX_ATTEMPTS) throw e;
				System.out.println("NACO home page did not load, attempt " + attempt + " of " + MAX_ATTEMPTS + ". Refreshing.");
				driver.navigate().refresh();
			}
		}
		waitForClickable(County);

		
		County.click();
		Page2CountyExpolorerPage p2 =new Page2CountyExpolorerPage(driver);
		return p2;
		
		
	}
	
}
