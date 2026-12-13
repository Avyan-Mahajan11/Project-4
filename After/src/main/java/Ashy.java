import processing.core.PImage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class Ashy extends Movable{
    public static final String ASHY_KEY  = "ashy";
    public static final double ASHY_ACTION_PERIOD = 1;
    public static final double ASHY_ANIMATION_PERIOD = ASHY_ACTION_PERIOD/4;
    public static final int ASHY_DEFAULT_HEALTH = 10;
    private int health;
    private boolean alive;
    private List<PImage> animations;
    private int animNum = 0;

    public Ashy(String id, Point position, List<PImage> images, double actionPeriod, double animationPeriod, int health) {
        super(id, position, images, actionPeriod, animationPeriod);
        this.health = health;
        this.alive = true;
    }

    //increases the health of an ashy by 2
    public void increaseHealth() {
        this.health+= 2;
    }

    //decreases the health of an ashy by 1
    public void decreaseHealth() {
        this.health--;
    }

    //returns the health of the ashy
    public int getHealth() {
        return this.health;
    }

    //Makes ashy move, animate, die, and make a tree into a stump
    @Override
    public void executeActivity(WorldModel world, ImageStore imageStore, EventScheduler scheduler) {
        Optional<Entity> ashyTarget = world.findNearest(this.getPosition(), new ArrayList<>(List.of(Tree.class)));

        if (ashyTarget.isPresent()) {
            Point tgtPos = ashyTarget.get().getPosition();

            if (this.moveTo(world, ashyTarget.get(), scheduler, imageStore)) {
                Stump stump = new Stump(Stump.STUMP_KEY + "_" + ashyTarget.get().getId(), tgtPos, imageStore.getImageList(Stump.STUMP_KEY));

                world.addEntity(stump);
            }
        }
        if(this.alive)
            scheduler.scheduleEvent(this, new Activity(this, world, imageStore), this.getActionPeriod());
    }

    // moves the ashy to the nearest tree, and manages health
    public boolean moveTo(WorldModel world, Entity target, EventScheduler scheduler,ImageStore imageStore) {
        if (this.getPosition().adjacent(target.getPosition())) {
            if(handleHealth(world,this.getPosition(),scheduler, imageStore)) return false;
            setAnimation(imageStore.getImageList("ashy_burn"));
            world.removeEntity(scheduler, target);
            return true;
        } else {
            Point nextPos = this.nextPosition(world, target.getPosition());
            if(handleHealth(world,nextPos,scheduler, imageStore)) return false;
            if (!this.getPosition().equals(nextPos)) {
                world.moveEntity(scheduler, this, nextPos);
            }
            return false;
        }
    }

    //here to satisfy the inheritence, because I needed to change the method signature
    @Override
    public boolean moveTo(WorldModel world, Entity target, EventScheduler scheduler) {return false;}

    //Handles the health, and if the ashy is dead then it spawns a stump and crater
    private boolean handleHealth(WorldModel world, Point pos, EventScheduler scheduler, ImageStore imageStore){
        Background back = world.getBackgroundCell(pos);
        if(back.getId().equals("crater")){
            increaseHealth();
            setAnimation(imageStore.getImageList("ashy_heal"));
        }else{
            decreaseHealth();
            setAnimation(imageStore.getImageList("ashy_hurt"));
        }

        if(getHealth() < 0){
            this.alive = false;
            world.removeEntity(scheduler,this);
            world.addEntity(new Stump(Stump.STUMP_KEY + "_ashy",pos,imageStore.getImageList(Stump.STUMP_KEY)));
            world.setBackgroundCell(pos,new Background("crater",imageStore.getImageList("crater")));
        }
        return !this.alive;
    }

    //overrides the method to ignore stumps, letting ashy walk through them
    @Override
    public boolean isInvalidMove(WorldModel world, Point destination) {
        Optional<Entity> occ = world.getOccupant(destination);
        return occ.isPresent() && !(occ.get() instanceof Stump);
    }

    //helper method to set more than one frame of animation, and different sets for different cases
    public void setAnimation(List<PImage> imgs) {
        this.animations = imgs;
        this.animNum = 0;
    }

    //Rotates through the different frames of the animation
    @Override
    public PImage getCurrentImage() {
        if(this.animations == null)
            return super.getCurrentImage();
        return this.animations.get(this.animNum % this.animations.size());
    }

    //changes the animation to the next frame in the list
    @Override
    public void nextImage() {
        this.animNum++;
    }


}
