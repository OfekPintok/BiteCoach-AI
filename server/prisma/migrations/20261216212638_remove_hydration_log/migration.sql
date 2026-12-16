/*
  Warnings:

  - You are about to drop the `HydrationLog` table. If the table is not empty, all the data it contains will be lost.

*/
-- DropForeignKey
ALTER TABLE "HydrationLog" DROP CONSTRAINT "HydrationLog_userId_fkey";

-- DropTable
DROP TABLE "HydrationLog";
