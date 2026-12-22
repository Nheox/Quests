// Temporary, with try.yml: gives the Mac a Retina screen, as most people's have.
#import <CoreGraphics/CoreGraphics.h>
#import <Foundation/Foundation.h>

// A screen that is only drawn in memory. Apple has these without saying so.
@interface CGVirtualDisplayDescriptor : NSObject
@property(retain, nonatomic) dispatch_queue_t queue;
@property(retain, nonatomic) NSString *name;
@property(nonatomic) unsigned int maxPixelsWide, maxPixelsHigh, productID, vendorID, serialNum;
@property(nonatomic) CGSize sizeInMillimeters;
@end
@interface CGVirtualDisplayMode : NSObject
- (instancetype)initWithWidth:(unsigned int)width height:(unsigned int)height refreshRate:(double)rate;
@end
@interface CGVirtualDisplaySettings : NSObject
@property(nonatomic) unsigned int hiDPI;
@property(retain, nonatomic) NSArray *modes;
@end
@interface CGVirtualDisplay : NSObject
- (instancetype)initWithDescriptor:(CGVirtualDisplayDescriptor *)descriptor;
- (BOOL)applySettings:(CGVirtualDisplaySettings *)settings;
@property(readonly, nonatomic) unsigned int displayID;
@end

int main(void) {
  @autoreleasepool {
    setbuf(stdout, NULL);
    CGDirectDisplayID screen = CGMainDisplayID();
    NSDictionary *all = @{(__bridge NSString *)kCGDisplayShowDuplicateLowResolutionModes : @YES};
    NSArray *modes = CFBridgingRelease(CGDisplayCopyAllDisplayModes(screen, (__bridge CFDictionaryRef)all));
    CGDisplayModeRef best = NULL;
    printf("modes:");
    for (id each in modes) {
      CGDisplayModeRef mode = (__bridge CGDisplayModeRef)each;
      size_t width = CGDisplayModeGetWidth(mode), pixels = CGDisplayModeGetPixelWidth(mode);
      printf(" %zux%zu/%zu", width, CGDisplayModeGetHeight(mode), pixels);
      if (pixels == 2 * width && width >= 1000 && (!best || width < CGDisplayModeGetWidth(best))) best = mode;
    }
    printf("\n");
    CGDisplayConfigRef change;
    if (best) {
      CGBeginDisplayConfiguration(&change);
      CGConfigureDisplayWithDisplayMode(change, screen, best, NULL);
      int failed = CGCompleteDisplayConfiguration(change, kCGConfigurePermanently);
      printf("Retina mode %zux%zu: %d\n", CGDisplayModeGetWidth(best), CGDisplayModeGetHeight(best), failed);
      return 0;
    }
    CGVirtualDisplayDescriptor *what = [[NSClassFromString(@"CGVirtualDisplayDescriptor") alloc] init];
    what.queue = dispatch_get_main_queue();
    what.name = @"Retina";
    what.maxPixelsWide = 2560;
    what.maxPixelsHigh = 1600;
    what.sizeInMillimeters = CGSizeMake(290, 181);
    what.productID = 0x1234;
    what.vendorID = 0x3456;
    what.serialNum = 1;
    CGVirtualDisplay *display = [[NSClassFromString(@"CGVirtualDisplay") alloc] initWithDescriptor:what];
    CGVirtualDisplaySettings *how = [[NSClassFromString(@"CGVirtualDisplaySettings") alloc] init];
    how.hiDPI = 1;
    how.modes = @[ [[NSClassFromString(@"CGVirtualDisplayMode") alloc] initWithWidth:1280 height:800 refreshRate:60] ];
    BOOL made = display && [display applySettings:how];
    printf("a Retina screen in memory: %s, %u\n", made ? "yes" : "no", display.displayID);
    if (!made) return 1;
    [NSThread sleepForTimeInterval:2];
    CGBeginDisplayConfiguration(&change);
    CGConfigureDisplayOrigin(change, display.displayID, 0, 0);
    CGConfigureDisplayOrigin(change, screen, 1280, 0);
    printf("in front: %d\n", CGCompleteDisplayConfiguration(change, kCGConfigureForSession));
    printf("main screen %u, %zu points\n", CGMainDisplayID(), CGDisplayPixelsWide(CGMainDisplayID()));
    dispatch_main();
  }
}
