// not rat bro XD
package myau.events;

import myau.event.events.Event;
import myau.event.types.EventType;
import net.minecraft.entity.EntityLivingBase;

public class RenderLivingEvent implements Event {
    private final EventType type;
    private final EntityLivingBase entity;
    private final double x, y, z;
    private final float partialTicks;

    public RenderLivingEvent(EventType type, EntityLivingBase entity,
                             double x, double y, double z, float partialTicks) {
        this.type         = type;
        this.entity       = entity;
        this.x            = x;
        this.y            = y;
        this.z            = z;
        this.partialTicks = partialTicks;
    }

    // Legacy constructor so nothing else breaks
    public RenderLivingEvent(EventType type, EntityLivingBase entity) {
        this(type, entity, 0, 0, 0, 0);
    }

    public EventType getType()          { return this.type; }
    public EntityLivingBase getEntity() { return this.entity; }
    public double getX()                { return x; }
    public double getY()                { return y; }
    public double getZ()                { return z; }
    public float getPartialTicks()      { return partialTicks; }
}
