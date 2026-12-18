package net.mistersecret312.stonemedusa.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.phys.AABB;
import net.mistersecret312.stonemedusa.data_attachment.PetrificationAttachment;
import net.mistersecret312.stonemedusa.init.AttachmentTypeInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BasePressurePlateBlock.class)
public class BasePressurePlateBlockMixin
{
	@Inject(method = "getEntityCount(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/AABB;Ljava/lang/Class;)I",
	at = @At(value = "RETURN"), cancellable = true)
	private static void petrifiedCountMore(Level level, AABB box, Class<? extends Entity> entityClass,
										   CallbackInfoReturnable<Integer> cir)
	{
		List<? extends Entity> entities = level.getEntitiesOfClass(entityClass, box, entity ->
			{
				if(entity instanceof LivingEntity living)
				{
					return living.getData(AttachmentTypeInit.PETRIFICATION.get()).isFullyPetrified();
				}
				return false;
			});

		cir.setReturnValue(cir.getReturnValue() + entities.size()*5);
	}
}
