# Virtual Vending Machine: OCL Design-by-Contract

CSE 460 (Software Analysis and Design), Arizona State University, Fall 2026.

This project applies UML and OCL 2.4 design-by-contract to an existing Java
virtual vending machine (`VendingMachine_DbC`). The OCL contracts are checked in
Eclipse OCL, and a test class reproduces the defects the contracts exposed.

## Contents

| Folder | What it holds |
|---|---|
| `ocl-model/` | Eclipse OCL project: `VirtualVendingMachine.oclinecore` (contracts, with comments), `VirtualVendingMachineUML.ecore` (model used for validation), `ProductDatabase_test.xmi` (test objects) |
| `java/` | The vending machine source (`app`, `extern`, `gui`, `vendsys`, `images`, `text`) plus `DefectTests.java` |
| `diagrams/` | UML class diagrams, the PayMachine state machine with OCL guards, and the Astah project |

## Running

**OCL model:** import `ocl-model/` into Eclipse Modeling Tools with Eclipse OCL
installed. Open `ProductDatabase_test.xmi` with the Sample Reflective Ecore Model
Editor, right-click the root object and choose **Validate**.

**Java program:** import `java/` as an existing Eclipse project and run
`app.AppLoader`.

**Defect tests:** run `DefectTests` (default package) as a Java Application from
the `java/` folder. It prints, for each defect, the contract rule, the expected
result and the actual result. Note: D4 and D6 make card purchases and append
lines to `text/RECEIPT_LIST.txt`.

## Defects found by the contracts

| ID | Defect |
|---|---|
| D1 | Money stored as `double` (three dimes = 0.30000000000000004) |
| D2 | `takeOutChange()` short-changes by 5 cents depending on coin insertion order |
| D3 | `maximumChange()` computed in floating point |
| D4 | Card charged when cash equals the price ($0.00 receipt, account 0) |
| D5 | Purchases still possible when the machine is out of order |
| D6 | SunCard stays inserted after a card purchase |
| D7 | `insertDollar()` throws `NullPointerException` without a listener |
| D8 | `setSelectedItem()` throws `NullPointerException` without a listener |
| D9 | `deductBalance()` can make the balance negative |
| D10 | Product setters accept invalid values |
| D11 | `decrementQuantity()` ignores stock and assumes ID = array index |
| D12 | `insertSuncard()` accepts non-positive account numbers |

The contracts model money as Integer cents and use the Java field names.
