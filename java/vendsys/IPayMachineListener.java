/*     
 *    
 *  Author     : ACIMS
 *  Version    : 1.0 
 *  Date       : 04-17-2006
 */

package vendsys;

public interface IPayMachineListener
{
	public void returnChange(int iNumQuarters, int iNumDimes, int iNumNickels);
	public void balanceUpdated(double dBalance);
}
