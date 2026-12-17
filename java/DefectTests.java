import java.lang.reflect.Field;
import java.util.List;

import extern.MyProductDatabase;
import extern.Product;
import vendsys.*;

/**
 * Reproduces defects D1-D12 found by the OCL design-by-contract analysis.
 * Each test runs one scenario on the unchanged Java code and prints the
 * expected result (from the OCL contract) next to the actual result.
 *
 *   DEFECT  = the code breaks the contract (defect reproduced)
 *   OK      = the code behaves as the contract requires
 *
 * Put this file in the default package of the Java project and run it as a
 * Java Application from the project folder (it needs images/ and text/).
 * Note: D4 and D6 make card purchases, so they append lines to text/RECEIPT_LIST.txt.
 */
public class DefectTests
{
	// ------------------------------------------------------------ helpers
	static int q, d, n;          // coins returned through the listener
	static double shownBalance;  // last balance sent to the listener
	static int defects = 0, oks = 0;

	static VirtualVendingMachine machine(boolean withListener) throws Exception
	{
		VirtualVendingMachine vvm = new VirtualVendingMachine(new MyProductDatabase());
		if (withListener)
		{
			vvm.getPayMachine().setPayMachineListener(new IPayMachineListener()
			{
				public void returnChange(int a, int b, int c) { q += a; d += b; n += c; }
				public void balanceUpdated(double b) { shownBalance = b; }
			});
		}
		q = d = n = 0;
		return vvm;
	}

	static int returnedCents() { return 25 * q + 10 * d + 5 * n; }

	@SuppressWarnings("unchecked")
	static <T> T field(Object obj, String name) throws Exception
	{
		Field f = obj.getClass().getDeclaredField(name);
		f.setAccessible(true);
		return (T) f.get(obj);
	}

	static void setField(Object obj, String name, Object value) throws Exception
	{
		Field f = obj.getClass().getDeclaredField(name);
		f.setAccessible(true);
		f.set(obj, value);
	}

	static List<SuncardReceipt> receipts(PayMachine pm) throws Exception
	{
		CashRegister cr = field(pm, "m_crRegister");
		return field(cr, "m_alReceipts");
	}

	static void report(String id, String scenario, String contract, Object expected, Object actual, boolean ok)
	{
		System.out.println("[" + id + "] " + scenario);
		System.out.println("     contract : " + contract);
		System.out.println("     expected : " + expected);
		System.out.println("     actual   : " + actual);
		System.out.println("     result   : " + (ok ? "OK" : "DEFECT"));
		System.out.println();
		if (ok) oks++; else defects++;
	}

	// ------------------------------------------------------------ tests
	public static void main(String[] args) throws Exception
	{
		VirtualVendingMachine vvm;
		PayMachine pm;
		IProductInfo[] p;   // 0 Sprite .95, 1 Pepsi .95, 2 Mott's 1.95, 3 Doritos 1.15 (stock 0), 4 Granola .60

		// D1: money stored as double
		vvm = machine(true); pm = vvm.getPayMachine();
		pm.insertDime(); pm.insertDime(); pm.insertDime();
		report("D1", "Insert 3 dimes; read the balance",
			"PayablePrice / WholeNickels: money is whole cents (balance = 30)",
			0.30, pm.getBalance(), pm.getBalance() == 0.30);

		// D2a: short change after Cancel
		vvm = machine(true); pm = vvm.getPayMachine();
		pm.insertQuarter(); pm.insertDime(); pm.insertDime(); pm.insertDime();
		double bal = pm.getBalance();
		q = d = n = 0;
		pm.returnChange();
		report("D2", "Insert Q, D, D, D ($0.55); press Cancel  (stored balance " + bal + ")",
			"takeOutChange post: result.value() = amount",
			"55 cents", returnedCents() + " cents (Q=" + q + " D=" + d + " N=" + n + ")", returnedCents() == 55);

		// D2b: same amount, other order (for comparison)
		vvm = machine(true); pm = vvm.getPayMachine();
		pm.insertQuarter(); pm.insertQuarter(); pm.insertNickel();
		bal = pm.getBalance();
		q = d = n = 0;
		pm.returnChange();
		report("D2", "Insert Q, Q, N ($0.55); press Cancel  (stored balance " + bal + ")",
			"takeOutChange post: result.value() = amount",
			"55 cents", returnedCents() + " cents (Q=" + q + " D=" + d + " N=" + n + ")", returnedCents() == 55);

		// D2c: short change after a cash purchase
		vvm = machine(true); pm = vvm.getPayMachine(); p = vvm.getProducts();
		pm.insertDollar(); pm.insertDollar();
		q = d = n = 0;
		vvm.buyItem(p[4]);
		report("D2", "Insert $1, $1; buy Nature Valley ($0.60)",
			"takeOutChange post: result.value() = amount",
			"140 cents", returnedCents() + " cents (Q=" + q + " D=" + d + " N=" + n + ")", returnedCents() == 140);

		// D3: maximumChange() computed in floating point
		vvm = machine(true); pm = vvm.getPayMachine();
		CashRegister cr = field(pm, "m_crRegister");
		setField(cr, "m_iNumQuarters", 0); setField(cr, "m_iNumDimes", 3); setField(cr, "m_iNumNickels", 1);
		report("D3", "Register holds 0 quarters, 3 dimes, 1 nickel; ask maximumChange()",
			"maximumChange post: result is a whole multiple of 5 cents (35)",
			0.35, cr.maximumChange(), cr.maximumChange() == 0.35);

		// D4: card branch taken when cash equals the price (no card inserted)
		vvm = machine(true); pm = vvm.getPayMachine(); p = vvm.getProducts();
		pm.insertQuarter(); pm.insertQuarter(); pm.insertDime();      // $0.60
		int before = receipts(pm).size();
		vvm.buyItem(p[4]);                                          // Nature Valley $0.60
		List<SuncardReceipt> r = receipts(pm);
		String got = r.size() == before ? "no receipt"
			: "receipt for account " + r.get(r.size() - 1).getAccount() + ", amount " + r.get(r.size() - 1).getAmountDeducted();
		report("D4", "Insert exactly $0.60 in cash, no card; buy Nature Valley ($0.60)",
			"chargeAccount pre: CardInserted (account > 0) and CashTooLow (price > cash)",
			"cash sale, no receipt", got, r.size() == before);

		// D5: purchase while out of order
		vvm = machine(true); pm = vvm.getPayMachine(); p = vvm.getProducts();
		vvm.goOutOfOrder();
		pm.insertSuncard(1212121);
		int stock = p[0].getQuantity();
		vvm.buyItem(p[0]);
		report("D5", "Machine out of order; insert SunCard; buy Sprite",
			"buyItem pre: canBuy(p) requires not outOfOrder",
			"no sale (Sprite stock stays " + stock + ")", "Sprite stock now " + p[0].getQuantity(),
			p[0].getQuantity() == stock);

		// D6: card stays inserted after a card purchase
		vvm = machine(true); pm = vvm.getPayMachine(); p = vvm.getProducts();
		pm.insertSuncard(1212121);
		vvm.buyItem(p[0]);
		report("D6", "Insert SunCard; buy Sprite with the card",
			"chargeAccount post CardEjected: account = 0",
			"account 0 (card ejected)", "account " + pm.getAccount(), pm.getAccount() == 0);

		// D7: insertDollar() without a listener
		vvm = machine(false); pm = vvm.getPayMachine();
		String d7;
		try { pm.insertDollar(); d7 = "dollar accepted, balance " + pm.getBalance(); }
		catch (NullPointerException e) { d7 = "NullPointerException"; }
		report("D7", "No GUI listener registered; insert $1",
			"listener : IPayMachineListener[?] (may be null)",
			"dollar accepted, balance 1.0", d7, !d7.startsWith("Null"));

		// D8: setSelectedItem() without a listener
		vvm = machine(false); p = vvm.getProducts();
		String d8;
		try { vvm.getProductSelector().setSelectedItem(p[0]); d8 = "selected"; }
		catch (NullPointerException e) { d8 = "NullPointerException"; }
		report("D8", "No GUI listener registered; select Sprite",
			"setSelectedItem post: m_piSelectedItem = piProduct",
			"selected", d8, d8.equals("selected"));

		// D9: deductBalance() can make the balance negative
		vvm = machine(true); pm = vvm.getPayMachine();
		pm.insertQuarter();
		String d9;
		try { pm.deductBalance(1.00); d9 = "balance " + pm.getBalance(); }
		catch (RuntimeException e) { d9 = "rejected (" + e.getClass().getSimpleName() + ")"; }
		report("D9", "Balance $0.25; deductBalance($1.00)",
			"deductBalance pre: amount <= balance;  inv BalanceInRange: balance >= 0",
			"rejected, balance stays 0.25", d9, !d9.startsWith("balance -"));

		// D10: Product setters accept invalid values
		vvm = machine(true); p = vvm.getProducts();
		Product sprite = (Product) p[0];
		sprite.setPrice(-1.00); sprite.setName(""); sprite.setQuantity(-3);
		report("D10", "setPrice(-1.00), setName(\"\"), setQuantity(-3) on Sprite",
			"setter pre: price > 0 and mod 5 = 0, name not empty, quantity >= 0",
			"all three rejected",
			"price " + sprite.getPrice() + ", name \"" + sprite.getName() + "\", quantity " + sprite.getQuantity(),
			sprite.getPrice() > 0 && !sprite.getName().isEmpty() && sprite.getQuantity() >= 0);

		// D11a: decrementQuantity() on a sold-out product
		MyProductDatabase db = new MyProductDatabase();
		IProductInfo doritos = db.getProducts()[3];
		String d11;
		try { db.decrementQuantity(doritos); d11 = "Doritos quantity " + doritos.getQuantity(); }
		catch (RuntimeException e) { d11 = "rejected"; }
		report("D11", "Doritos has stock 0; decrementQuantity(Doritos)",
			"decrementQuantity pre: InStock (quantity > 0);  inv NonNegativeStock",
			"rejected, quantity stays 0", d11, !d11.contains("-1"));

		// D11b: product not in the database but with an ID that matches an index
		db = new MyProductDatabase();
		int pepsiBefore = db.getProducts()[1].getQuantity();
		Product stranger = new Product(1, "Not in this machine", "", null, 0.95, 5);
		String d11b;
		try { db.decrementQuantity(stranger); d11b = "Pepsi quantity " + db.getProducts()[1].getQuantity(); }
		catch (RuntimeException e) { d11b = "rejected"; }
		report("D11", "decrementQuantity(product with ID 1 that is NOT in the database)",
			"decrementQuantity pre: KnownProduct (products->includes(piProduct))",
			"rejected, Pepsi stays " + pepsiBefore, d11b, d11b.equals("rejected"));

		// D12: insertSuncard() accepts any number
		vvm = machine(true); pm = vvm.getPayMachine();
		pm.insertSuncard(-5);
		report("D12", "insertSuncard(-5)",
			"insertSuncard pre: account > 0",
			"rejected, account stays 0", "account " + pm.getAccount(), pm.getAccount() == 0);

		System.out.println("==== " + defects + " defect(s) reproduced, " + oks + " scenario(s) OK ====");
	}
}
