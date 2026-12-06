package de.northtommy.hibiscus.syncNorthTommy.traderepublic;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ShellEvent;
import org.eclipse.swt.events.ShellListener;
import org.eclipse.swt.widgets.Composite;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.dialogs.AbstractDialog;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.gui.util.SimpleContainer;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;

/**
 * Modal dialog asking the user to confirm the login in the Trade Republic app.
 * The dialog is opened in its own thread (AbstractDialog.open() blocks the caller),
 * so the login process can be polled meanwhile. When polling is finished, the caller
 * closes the dialog with close(). If the user cancels (button, escape or window close),
 * isCancelled() returns true.
 */
public class TraderepublicConfirmDialog extends AbstractDialog<Object>
{
	private final static int WINDOW_WIDTH = 400;

	private final String text;
	// set as soon as the dialog is painted - the shell exists then and close() works
	private volatile boolean opened = false;
	private volatile boolean cancelled = false;

	public TraderepublicConfirmDialog(String title, String text)
	{
		super(AbstractDialog.POSITION_CENTER);
		this.text = text;
		this.setTitle(title);
		this.setSize(WINDOW_WIDTH, SWT.DEFAULT);
		this.setSideImage(SWTUtil.getImage("dialog-information-large.png"));
	}

	/**
	 * Opens the dialog in its own thread and waits until it is shown.
	 * @param timeoutMs maximum time to wait for the dialog
	 * @return true if the dialog is shown, false if it could not be opened in time
	 * @throws InterruptedException
	 */
	public boolean openInBackground(long timeoutMs) throws InterruptedException
	{
		Thread dialogThread = new Thread(() -> {
			try
			{
				open();
			}
			catch (OperationCanceledException e)
			{
				cancelled = true;
			}
			catch (Exception e)
			{
				Logger.error("unable to show Trade Republic confirmation dialog", e);
			}
		}, "TraderepublicConfirmDialog");
		dialogThread.setDaemon(true);
		dialogThread.start();

		long start = System.currentTimeMillis();
		while (!opened && dialogThread.isAlive() && ((System.currentTimeMillis() - start) < timeoutMs))
		{
			Thread.sleep(50);
		}
		return opened && dialogThread.isAlive();
	}

	/**
	 * @return true if the user cancelled the dialog
	 */
	public boolean isCancelled()
	{
		return cancelled;
	}

	@Override
	protected void paint(Composite parent) throws Exception
	{
		Container c = new SimpleContainer(parent, true);
		c.addText(this.text, true);

		ButtonArea buttons = new ButtonArea();
		buttons.addButton("Abbrechen", new Action() {
			public void handleAction(Object context) throws ApplicationException
			{
				throw new OperationCanceledException("Trade Republic login cancelled by user");
			}
		}, null, false, "process-stop.png");
		c.addButtonArea(buttons);

		// closing the window is treated as cancel as well (same as in Jameica LoginDialog)
		addShellListener(new ShellListener() {
			public void shellClosed(ShellEvent e) {
				throw new OperationCanceledException("Trade Republic login cancelled via close button");
			}
			public void shellActivated(ShellEvent e) {}
			public void shellDeactivated(ShellEvent e) {}
			public void shellDeiconified(ShellEvent e) {}
			public void shellIconified(ShellEvent e) {}
		});

		getShell().setMinimumSize(getShell().computeSize(WINDOW_WIDTH, SWT.DEFAULT));

		// shell exists now - the caller may start polling and close the dialog at any time
		opened = true;
	}

	@Override
	protected Object getData() throws Exception
	{
		return null;
	}
}
