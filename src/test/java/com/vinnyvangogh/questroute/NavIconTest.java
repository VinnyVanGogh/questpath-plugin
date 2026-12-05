package com.vinnyvangogh.questroute;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import net.runelite.client.util.ImageUtil;
import org.junit.Test;

public class NavIconTest
{
	@Test
	public void iconResourceLoads()
	{
		assertNotNull("icon.png is not packaged next to the plugin class",
			QuestRoutePlugin.class.getResourceAsStream("icon.png"));
		assertNotNull(ImageUtil.loadImageResource(QuestRoutePlugin.class, "icon.png"));
	}

	@Test
	public void sidebarIconIs16x16AndNotBlank()
	{
		BufferedImage icon = QuestRoutePlugin.icon();
		assertEquals(16, icon.getWidth());
		assertEquals(16, icon.getHeight());

		int opaque = 0;
		for (int x = 0; x < icon.getWidth(); x++)
		{
			for (int y = 0; y < icon.getHeight(); y++)
			{
				if ((icon.getRGB(x, y) >>> 24) != 0)
				{
					opaque++;
				}
			}
		}
		assertTrue("icon mostly transparent: " + opaque, opaque > 40);
	}
}
