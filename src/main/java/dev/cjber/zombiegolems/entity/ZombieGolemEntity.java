package dev.cjber.zombiegolems.entity;

import dev.cjber.zombiegolems.ZombieGolems;
import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.IronGolemWanderAroundGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderNearTargetGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class ZombieGolemEntity extends IronGolemEntity implements Monster {
  public ZombieGolemEntity(EntityType<? extends IronGolemEntity> entityType, World world) {
    super(entityType, world);
  }

  public static DefaultAttributeContainer.Builder createZombieGolemAttributes() {
    ZombieGolemsConfig config = ZombieGolems.config();
    return MobEntity.createMobAttributes()
        .add(EntityAttributes.GENERIC_MAX_HEALTH, config.golemMaxHealth)
        .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, config.golemMovementSpeed)
        .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
        .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, config.golemAttackDamage)
        .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
  }

  @Override
  protected void initGoals() {
    this.goalSelector.add(1, new MeleeAttackGoal(this, 1.0, true));
    this.goalSelector.add(2, new WanderNearTargetGoal(this, 0.9, 32.0F));
    this.goalSelector.add(4, new IronGolemWanderAroundGoal(this, 0.6));
    this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
    this.goalSelector.add(8, new LookAroundGoal(this));
    this.targetSelector.add(1, new RevengeGoal(this));
    this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    this.targetSelector.add(2, new ActiveTargetGoal<>(this, VillagerEntity.class, true));
    this.targetSelector.add(
        2,
        new ActiveTargetGoal<>(
            this,
            IronGolemEntity.class,
            10,
            true,
            false,
            entity -> entity != this && !(entity instanceof ZombieGolemEntity)));
  }

  @Override
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ENTITY_ZOMBIE_VILLAGER_HURT;
  }

  @Override
  protected SoundEvent getDeathSound() {
    return SoundEvents.ENTITY_ZOMBIE_VILLAGER_DEATH;
  }

  @Override
  protected ActionResult interactMob(PlayerEntity player, Hand hand) {
    return ActionResult.PASS;
  }
}
