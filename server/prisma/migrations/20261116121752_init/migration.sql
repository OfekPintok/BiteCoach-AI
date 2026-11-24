-- CreateTable
CREATE TABLE "User" (
    "id" TEXT NOT NULL,
    "email" TEXT NOT NULL,
    "passwordHash" TEXT,
    "authProvider" TEXT NOT NULL DEFAULT 'EMAIL',
    "name" TEXT NOT NULL DEFAULT '',
    "goalsConfigured" BOOLEAN NOT NULL DEFAULT false,
    "dailyCalories" INTEGER NOT NULL DEFAULT 2000,
    "dailyProteinGrams" DOUBLE PRECISION NOT NULL DEFAULT 150.0,
    "dailyCarbsGrams" DOUBLE PRECISION NOT NULL DEFAULT 200.0,
    "dailyFatGrams" DOUBLE PRECISION NOT NULL DEFAULT 67.0,
    "dailyWaterMl" INTEGER NOT NULL DEFAULT 2500,
    "bodyMetrics" JSONB,
    "notificationPreferences" JSONB NOT NULL DEFAULT '{"skippedMealsEnabled":true,"hydrationAlertsEnabled":true,"quietHours":{"startTime":"22:00","endTime":"08:00"}}',
    "languagePreference" TEXT NOT NULL DEFAULT 'en',
    "timezone" TEXT NOT NULL DEFAULT 'UTC',
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "User_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "Meal" (
    "id" TEXT NOT NULL,
    "userId" TEXT NOT NULL,
    "clientId" TEXT NOT NULL,
    "timestampEpochMillis" BIGINT NOT NULL,
    "rawInput" TEXT NOT NULL,
    "openingText" TEXT NOT NULL,
    "items" JSONB NOT NULL,
    "totals" JSONB NOT NULL,
    "coachTip" TEXT NOT NULL DEFAULT '',
    "note" TEXT,
    "source" TEXT NOT NULL DEFAULT 'AI',
    "chatInteractions" JSONB NOT NULL DEFAULT '[]',
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "Meal_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "HydrationLog" (
    "id" TEXT NOT NULL,
    "userId" TEXT NOT NULL,
    "date" TEXT NOT NULL,
    "waterMl" INTEGER NOT NULL DEFAULT 0,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "HydrationLog_pkey" PRIMARY KEY ("id")
);

-- CreateIndex
CREATE UNIQUE INDEX "User_email_key" ON "User"("email");

-- CreateIndex
CREATE INDEX "Meal_userId_timestampEpochMillis_idx" ON "Meal"("userId", "timestampEpochMillis");

-- CreateIndex
CREATE UNIQUE INDEX "Meal_userId_clientId_key" ON "Meal"("userId", "clientId");

-- CreateIndex
CREATE UNIQUE INDEX "HydrationLog_userId_date_key" ON "HydrationLog"("userId", "date");

-- AddForeignKey
ALTER TABLE "Meal" ADD CONSTRAINT "Meal_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "HydrationLog" ADD CONSTRAINT "HydrationLog_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE CASCADE ON UPDATE CASCADE;
