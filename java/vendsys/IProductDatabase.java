/*     
 *    
 *  Author     : ACIMS
 *  Version    : 1.0 
 *  Date       : 04-17-2006
 */

package vendsys;

public interface IProductDatabase
{
	public IProductInfo[] getProducts();
	public void decrementQuantity(IProductInfo piProduct);
}
