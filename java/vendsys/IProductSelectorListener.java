/*     
 *    
 *  Author     : ACIMS
 *  Version    : 1.0 
 *  Date       : 04-17-2006
 */

package vendsys;

public interface IProductSelectorListener
{
	public void updateDisplay(IProductInfo[] piProducts);
	public void itemSelected(IProductInfo piProduct);
	public void itemDeselected(IProductInfo piProduct);
}
